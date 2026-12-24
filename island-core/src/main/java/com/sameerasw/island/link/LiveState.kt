package com.sameerasw.island.link

import android.os.Bundle
import com.sameerasw.island.bridge.BridgeState
import com.sameerasw.island.bridge.BridgeStatus
import com.sameerasw.island.bridge.SystemBridge
import com.sameerasw.island.remote.RemoteProviderOptions
import com.sameerasw.island.sdk.IslandOptionPayload
import com.sameerasw.island.state.IslandItemsState
import com.sameerasw.island.state.IslandPresence
import com.sameerasw.island.ui.IslandBackdropBlurSupport

// What the settings app shows about the running pill
internal object LiveState {
    private const val BRIDGE_STATE = "bridge_state"
    private const val BRIDGE_FEATURES = "bridge_features"
    private const val BRIDGE_LONG_PRESS = "bridge_long_press"
    private const val BRIDGE_DUO_ACTIONS = "bridge_duo_actions"
    private const val PRESENCE = "presence"
    private const val OPTIONS = "options"
    private const val OPTION_KEYS = "keys"
    private const val OPTION_TITLES = "titles"
    private const val OPTION_CHECKED = "checked"
    private const val BLUR_LAYER = "blur_layer"

    fun capture(): Bundle = Bundle().apply {
        val bridge = SystemBridge.current.status.value
        putString(BRIDGE_STATE, bridge.state.name)
        putStringArrayList(BRIDGE_FEATURES, ArrayList(bridge.features))
        putString(BRIDGE_LONG_PRESS, bridge.longPressLabel)
        bridge.duoActions?.let { labels -> putBundle(BRIDGE_DUO_ACTIONS, Bundle().apply { labels.forEach { (gesture, label) -> putString(gesture, label) } }) }
        putBundle(PRESENCE, Bundle().apply { IslandItemsState.presence.value.forEach { (key, value) -> putString(key, value.name) } })
        putBundle(
            OPTIONS,
            Bundle().apply {
                RemoteProviderOptions.options.value.forEach { (packageName, options) ->
                    putBundle(
                        packageName,
                        Bundle().apply {
                            putStringArrayList(OPTION_KEYS, ArrayList(options.map { it.key }))
                            putStringArrayList(OPTION_TITLES, ArrayList(options.map { it.title }))
                            putBooleanArray(OPTION_CHECKED, options.map { it.checked }.toBooleanArray())
                        },
                    )
                }
            },
        )
        IslandBackdropBlurSupport.layerWorked?.let { putBoolean(BLUR_LAYER, it) }
    }

    fun apply(state: Bundle) {
        SystemBridge.current.showStatus(
            BridgeStatus(
                state = BridgeState.entries.firstOrNull { it.name == state.getString(BRIDGE_STATE) } ?: BridgeState.UNAVAILABLE,
                features = state.getStringArrayList(BRIDGE_FEATURES).orEmpty().toSet(),
                longPressLabel = state.getString(BRIDGE_LONG_PRESS),
                duoActions = state.getBundle(BRIDGE_DUO_ACTIONS)?.let { labels ->
                    labels.keySet().mapNotNull { gesture -> labels.getString(gesture)?.let { gesture to it } }.toMap()
                },
            ),
        )
        val presence = state.getBundle(PRESENCE) ?: Bundle.EMPTY
        IslandItemsState.presence.value = presence.keySet()
            .mapNotNull { key -> IslandPresence.entries.firstOrNull { it.name == presence.getString(key) }?.let { key to it } }
            .toMap()
        val options = state.getBundle(OPTIONS) ?: Bundle.EMPTY
        RemoteProviderOptions.show(options.keySet().associateWith { optionsOf(options.getBundle(it) ?: Bundle.EMPTY) })
        IslandBackdropBlurSupport.layerWorked = if (state.containsKey(BLUR_LAYER)) state.getBoolean(BLUR_LAYER) else null
    }

    private fun optionsOf(bundle: Bundle): List<IslandOptionPayload> {
        val titles = bundle.getStringArrayList(OPTION_TITLES).orEmpty()
        val checked = bundle.getBooleanArray(OPTION_CHECKED) ?: BooleanArray(0)
        return bundle.getStringArrayList(OPTION_KEYS).orEmpty().mapIndexed { index, key ->
            IslandOptionPayload(key = key, title = titles.getOrElse(index) { "" }, checked = checked.getOrElse(index) { false })
        }
    }
}
