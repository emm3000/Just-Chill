package com.emm.justchill.core.domain.shared.backup.cloud

data class CopyInAccount(val isHeld: Boolean, val hasCopyOfAnotherPhone: Boolean) {

    companion object {
        val NotKnown = CopyInAccount(isHeld = false, hasCopyOfAnotherPhone = false)
    }
}
