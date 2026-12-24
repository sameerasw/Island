package com.sameerasw.island.remote

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.bridge.api.IslandBridgeContract
import com.sameerasw.island.data.IslandSettings
import com.sameerasw.island.plugins.BaseIslandPlugin

class RemoteProvidersPlugin : BaseIslandPlugin() {
    override val id = "remote_providers"

    override val settingKeys = setOf(
        IslandSettings.KEY_ISLAND_PROVIDERS,
        IslandSettings.KEY_ISLAND_PROVIDERS_HIDDEN,
        IslandSettings.KEY_ISLAND_PROVIDERS_CHIP,
        IslandSettings.KEY_ISLAND_PROVIDERS_ATTACHMENTS_BLOCKED,
        IslandSettings.KEY_ISLAND_ATTACHMENTS,
    )

    private val connections = HashMap<String, ProviderConnection>()
    private var receiver: BroadcastReceiver? = null
    private var appliedChips: Set<String>? = null
    private var appliedAttachments: Set<String>? = null

    override fun onStart() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = refresh()
        }
        this.receiver = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        receiver?.let { context.unregisterReceiver(it) }
        receiver = null
        connections.values.forEach { it.disconnect() }
        connections.clear()
    }

    override fun refresh() {
        val c = ctx ?: return
        val trust = ProviderTrustStore(settings)
        val wanted = ProviderDiscovery.query(context)
            .filter { trust.isEnabled(it.packageName) && trust.isVerified(context, it.packageName) }
            .filter { it.packageName !in IslandBridgeContract.HOST_PACKAGES || SystemBridge.current.connected }
            .associateBy { it.packageName }

        connections.keys.filter { it !in wanted }.forEach { connections.remove(it)?.disconnect() }
        wanted.forEach { (pkg, info) ->
            if (pkg in connections) return@forEach
            val connection = ProviderConnection(
                context = context,
                settings = settings,
                info = info,
                scope = c.scope,
                request = c.request,
                onItemsChanged = ::publishAll,
                onUnauthorized = { onProviderUnauthorized(pkg) },
            )
            connections[pkg] = connection
            connection.connect()
        }
        val chips = trust.chipped()
        val attachments = trust.attachmentsBlocked()
        if (chips != appliedChips || attachments != appliedAttachments) {
            appliedChips = chips
            appliedAttachments = attachments
            connections.values.forEach { it.remap() }
        }
        publishAll()
    }

    fun onBridgeChanged() {
        refresh()
        connections.values.forEach { it.reattach() }
    }

    override fun onScreenStateChanged() {
        connections.values.forEach { it.refreshHostInfo() }
        publishAll()
    }

    private fun onProviderUnauthorized(packageName: String) {
        ProviderTrustStore(settings).disable(packageName)
        connections.remove(packageName)?.disconnect()
        publishAll()
    }

    private fun publishAll() {
        if (ctx == null) return
        val trust = ProviderTrustStore(settings)
        val hidden = trust.hiddenFromIsland()
        publish(connections.filterKeys { it !in hidden }.values.flatMap { it.items.value })
    }
}
