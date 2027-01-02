package `in`.iambhvsh.haze.data.cast

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * This phone's IPv4 address on the network the receiver is on: the interface that shares
 * the receiver's subnet, else the first private address on Wi-Fi/Ethernet.
 */
internal fun findLanAddressFor(receiver: InetAddress?): String? {
    val candidates = runCatching { NetworkInterface.getNetworkInterfaces()?.toList().orEmpty() }
        .getOrDefault(emptyList())
        .filter { runCatching { it.isUp && !it.isLoopback }.getOrDefault(false) }
        .flatMap { network ->
            network.interfaceAddresses
                .filter { it.address is Inet4Address }
                .map { network.name.orEmpty() to it }
        }
    val target = receiver as? Inet4Address
    if (target != null) {
        candidates.firstOrNull { (_, address) ->
            sameSubnet(address.address, target, address.networkPrefixLength.toInt())
        }?.let { return it.second.address.hostAddress }
    }
    return candidates
        .filter { (_, address) -> address.address.isSiteLocalAddress }
        .minByOrNull { (name, _) ->
            when {
                name.startsWith("wlan") -> 0
                name.startsWith("eth") || name.startsWith("ap") || name.startsWith("swlan") -> 1
                else -> 2
            }
        }?.second?.address?.hostAddress
}

private fun sameSubnet(local: InetAddress, remote: InetAddress, prefixLength: Int): Boolean {
    if (prefixLength !in 1..32) return false
    val a = local.address
    val b = remote.address
    if (a.size != 4 || b.size != 4) return false
    val mask = if (prefixLength == 32) -1 else ((-1L shl (32 - prefixLength)) and 0xFFFFFFFFL).toInt()
    val left = ((a[0].toInt() and 0xFF) shl 24) or ((a[1].toInt() and 0xFF) shl 16) or
        ((a[2].toInt() and 0xFF) shl 8) or (a[3].toInt() and 0xFF)
    val right = ((b[0].toInt() and 0xFF) shl 24) or ((b[1].toInt() and 0xFF) shl 16) or
        ((b[2].toInt() and 0xFF) shl 8) or (b[3].toInt() and 0xFF)
    return (left and mask) == (right and mask)
}
