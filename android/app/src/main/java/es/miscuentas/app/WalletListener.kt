package es.miscuentas.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Lee solo las notificaciones de Google Wallet y apunta los pagos. */
class WalletListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in PACKAGES) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()

        val payment = PaymentParser.parse(title, text)
        WalletStore.log(
            this, title, text,
            payment?.let { "%.2f € · %s".format(it.cents / 100.0, it.merchant) } ?: "no es un pago"
        )
        if (payment == null) return

        val sig = "${sbn.key}|${payment.cents}|${payment.merchant}"
        WalletStore.add(this, sig, payment.cents, payment.merchant, sbn.postTime)
    }

    companion object {
        val PACKAGES = setOf("com.google.android.apps.walletnfcrel")
    }
}
