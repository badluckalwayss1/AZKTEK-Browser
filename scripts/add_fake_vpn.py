from pathlib import Path

path = Path("app/src/main/java/com/azktek/browser/SettingsActivity.kt")
source = path.read_text(encoding="utf-8")

row_marker = '        addDivider(advanced)\n        addRow(advanced, "About AZKTEK", "Version 1.0", "A") { showAbout() }'
row_replacement = '''        addDivider(advanced)
        val demoVpnConnected = prefs.getBoolean("demo_vpn_connected", false)
        val demoVpnServer = prefs.getString("demo_vpn_server", "Singapore") ?: "Singapore"
        addRow(
            advanced,
            "VPN (Demo)",
            "${if (demoVpnConnected) "Demo connected" else "Demo disconnected"} · $demoVpnServer · Not a real VPN",
            "VPN"
        ) {
            showDemoVpn()
        }
        addDivider(advanced)
        addRow(advanced, "About AZKTEK", "Version 1.0", "A") { showAbout() }'''

if "private fun showDemoVpn()" not in source:
    if row_marker not in source:
        raise SystemExit("Could not find the Advanced settings insertion point; refusing to modify source.")
    source = source.replace(row_marker, row_replacement, 1)

    function_marker = "    private fun openGoogleServices() {"
    demo_function = '''    /** Visual-only VPN demo. It does not create a tunnel or protect network traffic. */
    private fun showDemoVpn() {
        val servers = arrayOf(
            "Singapore", "United States", "United Kingdom",
            "Germany", "Japan", "Netherlands"
        )
        val currentServer = prefs.getString("demo_vpn_server", "Singapore") ?: "Singapore"
        val selected = servers.indexOf(currentServer).coerceAtLeast(0)
        val connected = prefs.getBoolean("demo_vpn_connected", false)
        val warning = "Visual demo only. This does NOT create a VPN connection, encrypt traffic, hide your IP address, or protect browsing. Internet traffic continues normally."

        AlertDialog.Builder(this)
            .setTitle("VPN Demo · ${if (connected) "Connected" else "Disconnected"}")
            .setMessage(warning)
            .setSingleChoiceItems(servers, selected) { _, which ->
                prefs.edit().putString("demo_vpn_server", servers[which]).apply()
            }
            .setPositiveButton("Connect (Demo)") { _, _ ->
                prefs.edit().putBoolean("demo_vpn_connected", true).apply()
                Toast.makeText(
                    this,
                    "Demo status enabled — no VPN protection is active",
                    Toast.LENGTH_LONG
                ).show()
                render()
            }
            .setNeutralButton("Disconnect") { _, _ ->
                prefs.edit().putBoolean("demo_vpn_connected", false).apply()
                Toast.makeText(this, "VPN demo disconnected", Toast.LENGTH_SHORT).show()
                render()
            }
            .setNegativeButton("Close", null)
            .show()
    }

'''
    if function_marker not in source:
        raise SystemExit("Could not find method insertion point; refusing to modify source.")
    source = source.replace(function_marker, demo_function + function_marker, 1)
    path.write_text(source, encoding="utf-8")
else:
    print("VPN demo already present; no changes needed.")

print("Visual-only VPN demo patch applied.")
