package com.argos.networking

/** A detected change between two network scanner snapshots. */
data class DeviceMonitorChange(
    val ip: Long,
    val name: String,
    val status: String,
    val kind: String
)

/** Pure snapshot comparison used by Device Monitoring and unit tests. */
object DeviceMonitorLogic {
    fun detectChanges(
        previous: Map<Long, String>,
        current: Map<Long, String>,
    ): List<DeviceMonitorChange> {
        if (previous.isEmpty()) return emptyList()
        val changes = buildList {
            current.forEach { (ip, name) ->
                if (ip !in previous) {
                    add(DeviceMonitorChange(ip, name, "New device detected", "device_added"))
                }
            }
            previous.forEach { (ip, name) ->
                if (ip !in current) {
                    add(DeviceMonitorChange(ip, name, "Missing from latest scan", "device_missing"))
                }
            }
        }
        return changes
    }
}
