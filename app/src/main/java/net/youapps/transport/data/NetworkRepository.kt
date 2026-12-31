package net.youapps.transport.data

import de.schildbach.pte.NetworkId
import net.youapps.transport.data.transport.PTETransportProvider
import net.youapps.transport.data.transport.TransportProvider

class NetworkRepository {
    lateinit var provider: TransportProvider
        private set

    fun updateProvider(networkId: NetworkId) {
        val network = TransportNetworks.networks.first { it.id == networkId }
        provider = PTETransportProvider(network.factory().apply {
            // many transport networks require a browser-like user agent
            setUserAgent(BROWSER_USER_AGENT)
        })
    }

    companion object {
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:160.0) Gecko/20100101 Firefox/158.0"
    }
}