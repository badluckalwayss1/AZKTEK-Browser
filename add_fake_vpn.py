from pathlib import Path

path = Path("app/src/main/java/com/azktek/browser/SettingsActivity.kt")
source = path.read_text(encoding="utf-8")

about_row = 'addRow(advanced, "About AZKTEK", "Version 1.0", "A") { showAbout() }'

if "private fun showDemoVpn()" not in source:
    row_start = source.find(about_row)
    if row_start < 0:
        raise SystemExit("Could not find the Advanced settings insertion point; refusing to modify source.")
    line_start = source.rfind("\n", 0, row_start) + 1
    line_end = source.find("\n", row_start)
    if line_end < 0:
        line_end = len(source)
    indent = source[line_start:row_start]
    original_row = source[line_start:line_end]
    row_replacement = f'''{indent}val demoVpnConnected = prefs.getBoolean("demo_vpn_connected", false)
{indent}val demoVpnServer = prefs.getString("demo_vpn_server", "Singapore") ?: "Singapore"
{indent}addRow(
{indent}    advanced,
{indent}    "VPN (Demo)",
{indent}    "${{if (demoVpnConnected) "Demo connected" else "Demo disconnected"}} · $demoVpnServer · Not a real VPN",
{indent}    "VPN"
{indent}) {{
{indent}    showDemoVpn()
{indent}}}
{indent}addDivider(advanced)
{original_row}'''
    source = source.replace(original_row, row_replacement, 1)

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
