package com.tutpro.baresip

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.tutpro.baresip.BaresipService.Companion.circleYellow
import com.tutpro.baresip.BaresipService.Companion.colorblind
import com.tutpro.baresip.BaresipService.Companion.uas
import com.tutpro.baresip.BaresipService.Companion.uasStatus

class UserAgent(val uap: Long, virtualAccount: Account? = null) {

    val account = virtualAccount ?: Account(Api.ua_account(uap))
    var status = R.drawable.circle_white
    internal var registration by androidx.compose.runtime.mutableStateOf(RegistrationState.UNREGISTERED)
        private set

    internal fun updateRegistration(state: RegistrationState) {
        registration = state
        updateStatus(when (state) {
            RegistrationState.REGISTERED -> BaresipService.circleGreen.getValue(colorblind)
            RegistrationState.REGISTERING -> circleYellow.getValue(colorblind)
            RegistrationState.UNREGISTERED -> R.drawable.circle_white
            else -> BaresipService.circleRed.getValue(colorblind)
        })
    }

    fun callAlloc(xCall: Long, videoMode: Int): Long {
        if (uap == 0L) return 0L
        return Api.ua_call_alloc(uap, xCall, videoMode)
    }

    fun add() {
        synchronized(uas) {
            val updatedUas = uas.value.toMutableList()
            val index = updatedUas.indexOfFirst { Utils.uriMatch(it.account.aor, this.account.aor) }
            if (index == -1)
                updatedUas.add(this)
            else if (updatedUas[index].uap == 0L && this.uap != 0L)
                updatedUas[index] = this
            else if (updatedUas[index].uap == this.uap)
                updatedUas[index].status = this.status
            else
                return
            uas.value = updatedUas.toList()
            uasStatus.value = statusMap()
        }
    }

    fun remove() {
        synchronized(uas) {
            val updatedUas = uas.value.toMutableList()
            updatedUas.remove(this)
            uas.value = updatedUas.toList()
            uasStatus.value = statusMap()
        }
    }

    fun updateStatus(status: Int) {
        synchronized(uas) {
            uas.value.find { it.uap == this.uap }?.status = status
            uasStatus.value = statusMap()
        }
    }

    fun replaceSipUri(uri: String): UserAgent? {
        if (currentCall() != null) return null
        val requestedAor = uri.substringBefore(';')
        if (uas.value.any { it !== this && Utils.uriMatch(it.account.aor, requestedAor) })
            return null

        allocatingReplacement.set(true)
        val pointer = try {
            uaAlloc(account.print(uri, includeSecrets = false))
        } finally {
            allocatingReplacement.remove()
        }
        if (pointer == 0L) return null

        val replacement = UserAgent(pointer)
        val next = replacement.account
        if (Api.account_set_auth_pass(next.accp, account.authPass) != 0 ||
            Api.account_set_stun_pass(next.accp, account.stunPass) != 0) {
            Api.ua_destroy(pointer)
            return null
        }

        next.authPass = account.authPass
        next.stunPass = account.stunPass
        if (account.telProvider == Utils.aorDomain(account.aor))
            next.telProvider = Utils.aorDomain(next.aor)

        val replaced = synchronized(uas) {
            val accounts = uas.value
            val index = accounts.indexOf(this)
            if (index < 0 || accounts.any { it !== this && Utils.uriMatch(it.account.aor, next.aor) }) {
                false
            } else {
                val updated = accounts.toMutableList().apply { set(index, replacement) }.toList()
                val cachedPassword = BaresipService.aorPasswords[account.aor]
                if (cachedPassword != null) BaresipService.aorPasswords[next.aor] = cachedPassword
                if (Account.saveAccounts(updated.map { it.account })) {
                    if (next.aor != account.aor) BaresipService.aorPasswords.remove(account.aor)
                    uas.value = updated
                    uasStatus.value = statusMap()
                    true
                } else {
                    if (next.aor != account.aor && cachedPassword != null)
                        BaresipService.aorPasswords.remove(next.aor)
                    false
                }
            }
        }
        Api.ua_destroy(if (replaced) uap else pointer)
        return if (replaced) replacement else null
    }

    fun calls(dir: String = ""): ArrayList<Call> {
        val result = ArrayList<Call>()
        synchronized(BaresipService.calls) {
            for (c in BaresipService.calls)
                if ((c.ua == this) && ((dir == "") || c.dir == dir)) result.add(c)
        }
        return result
    }

    fun currentCall(): Call? {
        synchronized(BaresipService.calls) {
            for (c in BaresipService.calls.reversed())
                if (c.ua == this) return c
        }
        return null
    }

    fun reRegister() {
        if (uap == 0L) return
        if (account.regint == 0) {
            updateRegistration(RegistrationState.UNREGISTERED)
            Api.ua_unregister(uap)
        } else {
            updateRegistration(RegistrationState.REGISTERING)
            if (Api.ua_register(uap) != 0)
                updateRegistration(RegistrationState.FAILED)
        }
    }

    fun makeDefault() {
        synchronized(uas) {
            val index = uas.value.indexOf(this)
            val updatedUas = uas.value.toMutableList()
            updatedUas.removeAt(index)
            updatedUas.add(0, this)
            uas.value = updatedUas.toList()
            uasStatus.value = statusMap()
        }
    }

    companion object {
        // ua_alloc emits CREATE synchronously on the allocating thread.
        internal val allocatingReplacement = ThreadLocal<Boolean>()


        fun ofAor(aor: String): UserAgent? {
            for (ua in uas.value)
                if (ua.account.aor == aor) return ua
            return null
        }

        fun ofDomain(domain: String): UserAgent? {
            for (ua in uas.value)
                if (Utils.aorDomain(ua.account.aor) == domain) return ua
            return null
        }

        fun ofUap(uap: Long): UserAgent? {
            for (ua in uas.value)
                if (ua.uap == uap) return ua
            return null
        }

        fun uaAlloc(uri: String): Long {
            val uap = Api.ua_alloc(uri)
            if (uap == 0L) Log.e(TAG, "Failed to allocate SIP user agent")
            return uap
        }

        fun findAorIndex(aor: String): Int? {
            for (i in uas.value.indices)
                if (uas.value[i].account.aor == aor) return i
            return null
        }

        fun register() {
            for (ua in uas.value)
                if (ua.account.regint > 0)
                    if (Api.ua_register(ua.uap) != 0)
                        Log.d(TAG, "Failed to register ${ua.account.aor}")
        }

        fun updateColorblindStatus() {
            synchronized(uas) {
                val updatedUas = uas.value.toMutableList()
                for (ua in updatedUas)
                    ua.status =
                        if (colorblind)
                            when (ua.status) {
                                R.drawable.circle_green -> R.drawable.circle_green_blind
                                R.drawable.circle_yellow -> R.drawable.circle_yellow_blind
                                R.drawable.circle_red -> R.drawable.circle_red_blind
                                else -> R.drawable.circle_white
                            }
                        else
                            when (ua.status) {
                                R.drawable.circle_green_blind -> R.drawable.circle_green
                                R.drawable.circle_yellow_blind -> R.drawable.circle_yellow
                                R.drawable.circle_red_blind -> R.drawable.circle_red
                                else -> R.drawable.circle_white
                            }
                uas.value = updatedUas.toList()
                uasStatus.value = statusMap()
            }
        }

        fun statusMap(): Map<String, Int> {
            val result = emptyMap<String, Int>().toMutableMap()
            for (ua in uas.value)
                result[ua.account.aor] = ua.status
            return result
        }
    }
}

