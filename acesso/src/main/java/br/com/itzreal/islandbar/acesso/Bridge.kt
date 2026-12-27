package br.com.itzreal.islandbar.acesso

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import rikka.shizuku.Shizuku

internal class Bridge(context: Context, val update: (String?) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val args = Shizuku.UserServiceArgs(ComponentName(context.packageName, ProfileApps::class.java.name))
        .daemon(false).processNameSuffix("profiles").version(2).debuggable(false)
    private var active = true
    private var binding = false
    var service: IProfileApps? = null
        private set
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            main.post {
                if (active) {
                    binding = false
                    service = IProfileApps.Stub.asInterface(binder)
                    update(if (service != null) null else "Não foi possível conectar ao Shizuku.")
                }
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) = disconnected()
    }
    private fun disconnected() {
        main.post {
            if (active) {
                service = null
                binding = false
                update("Conexão com Shizuku interrompida. Toque em Usar Shizuku.")
            }
        }
    }
    private val dead = Shizuku.OnBinderDeadListener { disconnected() }
    private val received = Shizuku.OnBinderReceivedListener { main.post { if (active) connect(false) } }
    private val permission = Shizuku.OnRequestPermissionResultListener { code, grant ->
        if (code == 741 && active) {
            if (grant == PackageManager.PERMISSION_GRANTED) connect(false)
            else update("Acesso pelo Shizuku não autorizado. A consulta normal continua disponível.")
        }
    }

    fun listen() {
        Shizuku.addRequestPermissionResultListener(permission)
        Shizuku.addBinderDeadListener(dead)
        Shizuku.addBinderReceivedListenerSticky(received)
    }

    fun connect(ask: Boolean) {
        if (binding || !active) return
        runCatching {
            if (!Shizuku.pingBinder()) {
                if (ask) update("Shizuku indisponível. Confira se o serviço está iniciado neste perfil.")
                return
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                if (ask) Shizuku.requestPermission(741)
                return
            }
            if (service?.asBinder()?.isBinderAlive == true) {
                if (ask) update(null)
                return
            }
            binding = true
            Shizuku.bindUserService(args, connection)
            main.postDelayed({
                if (active && binding) {
                    binding = false
                    update("O Shizuku não respondeu. Toque em Usar Shizuku para tentar de novo.")
                }
            }, 12000)
        }.onFailure {
            binding = false
            update("Falha de conexão com o Shizuku. A consulta normal continua disponível.")
        }
    }

    fun close() {
        active = false
        Shizuku.removeRequestPermissionResultListener(permission)
        Shizuku.removeBinderReceivedListener(received)
        Shizuku.removeBinderDeadListener(dead)
        if (binding || service != null) runCatching { Shizuku.unbindUserService(args, connection, true) }
    }
}
