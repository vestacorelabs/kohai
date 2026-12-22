package org.vestacorelabs.kohai

/*
 * The content check of a new post, before it is sent: the site's scan() (template.html) with the code check that
 * server_block.js adds. The same rules, in the same order, with the same texts (chk.*). The server checks again when
 * the post arrives; this only shows the writer what will be refused, and what is worth a second look.
 */
object Check {
    /** One finding: block, warn or info; the text key; the values that go into the text. */
    class Hit(val level: String, val key: String, val vars: Map<String, String> = emptyMap())

    private fun rx(p: String) = Regex(p, RegexOption.IGNORE_CASE)
    private fun org(key: String): Boolean = (Repo.D.optJSONObject("org")?.opt(key) ?: 1).let { it != 0 && it != false }
    private fun ipKind(a: String): String? {
        val p = a.split(".").map { it.toIntOrNull() ?: return null }
        if (p.size != 4 || p.any { it > 255 }) return null
        val x = p[0]; val y = p[1]
        if (x == 10 || (x == 172 && y in 16..31) || (x == 192 && y == 168)) return "private"
        if (x == 127 || x == 0 || (x == 169 && y == 254) || x >= 224 || (x == 100 && y in 64..127) || (x == 192 && y == 0 && p[2] == 2) ||
            (x == 198 && (y == 18 || y == 19 || (y == 51 && p[2] == 100))) || (x == 203 && y == 0 && p[2] == 113)) return "special"
        return "public"
    }
    private fun maskIp(a: String) = a.split(".").take(2).joinToString(".") + ".x.x"
    private fun maskTail(s: String) = if (s.length <= 4) "••••" else s.take(minOf(4, s.length / 3)) + "••••"
    private fun luhn(n: String): Boolean { var s = 0; var d = false
        for (i in n.length - 1 downTo 0) { var v = n[i] - '0'; if (d) { v *= 2; if (v > 9) v -= 9 }; s += v; d = !d }; return s % 10 == 0 }
    private fun idOk(n: String): Boolean { if (!Regex("^\\d{9}$").matches(n)) return false; var s = 0
        for (i in 0 until 9) { val v = (n[i] - '0') * ((i % 2) + 1); s += if (v > 9) v - 9 else v }; return s % 10 == 0 }
    private val CODE = Regex("<[/!?]?[A-Za-z]|<!--|(?:java|vb)script\\s*:|data\\s*:\\s*text/html|[\\u0000-\\u0008\\u000b\\u000c\\u000e-\\u001f\\u007f\\u202a-\\u202e\\u2066-\\u2069]", RegexOption.IGNORE_CASE)

    fun scan(text: String, pub: Boolean): List<Hit> {
        val out = ArrayList<Hit>()
        fun add(lv: String, key: String, vars: Map<String, String> = emptyMap()) { if (out.none { it.key == key && it.vars == vars }) out.add(Hit(lv, key, vars)) }
        val s = text; val low = s.lowercase()
        val orgName = Repo.orgName(T.lang)
        if (CODE.containsMatchIn(s)) add("block", "chk.code")
        if (org("chkPw")) {
            val pw = rx("(password|passwd|pwd|pass|סיסמ[הא]|סיסמת\\s+\\S+|קוד\\s+גישה|passcode|pin)\\s*(?:[:=]|היא|זה|-)\\s*(\\S+)").find(s)
            if (pw != null && !Regex("^(של|לא|את|שלך|שלו|חדשה|ישנה|זמנית)$").matches(pw.groupValues[2])) add("block", "chk.pwVal", mapOf("v" to maskTail(pw.groupValues[2])))
            else if (rx("(password|passwd|סיסמ[הא])").containsMatchIn(s)) add("info", "chk.pwWord")
            if (rx("\\b(admin|root|user(name)?|שם\\s*משתמש)\\s*[:/=]\\s*\\S+\\s*[/,]\\s*\\S+").containsMatchIn(s) || rx("\\b(admin/admin|root/root|admin:admin)\\b").containsMatchIn(s)) add("block", "chk.creds")
            listOf("AKIA[0-9A-Z]{16}" to "AWS", "gh[pousr]_[A-Za-z0-9]{30,}" to "GitHub", "xox[abprs]-[A-Za-z0-9-]{10,}" to "Slack", "\\bsk-[A-Za-z0-9_-]{20,}" to "API",
                "eyJ[A-Za-z0-9_-]{8,}\\.eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}" to "JWT", "-----BEGIN [A-Z ]*PRIVATE KEY-----" to "private key")
                .forEach { (r, n) -> if (Regex(r).containsMatchIn(s)) add("block", "chk.key", mapOf("n" to n)) }
            if (rx("\\b[a-z]+://[^\\s/:@]+:[^\\s/@]+@").containsMatchIn(s)) add("block", "chk.urlCreds")
            if (rx("[?&](token|key|apikey|api_key|secret|sig|signature|auth)=[^\\s&]{6,}").containsMatchIn(s)) add("block", "chk.urlToken")
            if (rx("(wpa|psk|wifi|wi-fi|וויפיי|ויפיי|רשת\\s+אלחוטית)[^\\n]{0,30}(key|password|סיסמ[הא]|מפתח)\\s*[:=]?\\s*\\S{6,}").containsMatchIn(s)) add("block", "chk.wifi")
        }
        if (org("chkIp")) {
            val ips = Regex("\\b(?:\\d{1,3}\\.){3}\\d{1,3}(?:/\\d{1,2})?\\b").findAll(s).map { it.value.substringBefore("/") }.distinct().toList()
            val priv = ips.filter { ipKind(it) == "private" }; val publ = ips.filter { ipKind(it) == "public" }
            if (publ.isNotEmpty()) add(if (pub) "block" else "warn", if (pub) "chk.pubIpPub" else "chk.pubIp", mapOf("v" to publ.joinToString(", ") { maskIp(it) }))
            if (rx("\\b(?:[23][0-9a-f]{3}):(?:[0-9a-f]{0,4}:){2,6}[0-9a-f]{0,4}\\b").containsMatchIn(s)) add(if (pub) "block" else "warn", "chk.v6")
            val host = rx("\\b[a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.(?:local|lan|corp|internal|intra|ad|home\\.arpa)\\b").find(s)
            val mac = rx("\\b(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}\\b").containsMatchIn(s)
            val port = rx("(?::|port\\s*|פורט\\s*)(22|23|3389|445|5900|8080|8443|161|1433|3306|5432|21)\\b").containsMatchIn(s) || rx("\\b(rdp|ssh|telnet|vnc|smb|snmp|winbox|anydesk|teamviewer)\\b").containsMatchIn(s)
            val site = rx("(סניף|branch|site|אתר)\\s*#?\\d+").containsMatchIn(s) || (orgName.isNotEmpty() && low.contains(orgName.lowercase()))
            val user = rx("\\b(admin|administrator|root|svc[_-]\\w+|[a-z]+\\.[a-z]+@)").containsMatchIn(s)
            val vpn = rx("\\b(vpn|firewall|fortigate|forti|pfsense|sonicwall|checkpoint|palo alto|mikrotik)\\b|חומת\\s*אש").containsMatchIn(s)
            if (priv.isNotEmpty() && pub) {
                val extras = listOfNotNull(if (host != null) T["s.chk.x.host"] else null, if (port) T["s.chk.x.port"] else null, if (site) T["s.chk.x.site"] else null,
                    if (user) T["s.chk.x.user"] else null, if (vpn) T["s.chk.x.vpn"] else null, if (mac) T["s.chk.x.mac"] else null)
                val v = priv.joinToString(", ") { maskIp(it) }
                if (extras.size >= 2) add("block", "chk.privMap", mapOf("v" to v, "x" to extras.joinToString(", ")))
                else if (extras.isNotEmpty()) add("warn", "chk.privPlus", mapOf("v" to v, "x" to extras.joinToString(", ")))
                else add("info", "chk.privOnly", mapOf("v" to v))
            }
            if (host != null) add(if (pub) "warn" else "info", "chk.host", mapOf("v" to host.value))
            if (mac && pub) add("warn", "chk.mac")
            if (port && pub && (publ.isNotEmpty() || host != null)) add("block", "chk.exposed")
        }
        if (org("chkPhone")) {
            Regex("(?:\\+972[-\\s]?|\\b0)(?:5\\d|[2-489]|7\\d)[-\\s]?\\d{3}[-\\s]?\\d{4}\\b").find(s)?.let { add(if (pub) "block" else "warn", "chk.phone", mapOf("v" to maskTail(it.value.filter { c -> c.isDigit() }))) }
            Regex("\\b[\\w.+-]+@[\\w-]+\\.[\\w.-]+\\b").find(s)?.let { add(if (pub) "warn" else "info", "chk.email", mapOf("v" to it.value.replace(Regex("^(.).*@"), "$1•••@"))) }
            if (Regex("\\b\\d{9}\\b").findAll(s).any { idOk(it.value) }) add("block", "chk.id")
            if (Regex("\\b(?:\\d[ -]?){13,19}\\b").findAll(s).map { it.value.filter { c -> c.isDigit() } }.any { it.length >= 13 && luhn(it) }) add("block", "chk.card")
            if (pub && orgName.isNotEmpty() && low.contains(orgName.lowercase()) && Repo.D.optJSONObject("org")?.optString("orgShow", "name") != "name") add("warn", "chk.orgName", mapOf("v" to orgName))
        }
        // a public post is also checked for the names of the organization and of its units (template.html, the second scan)
        if (pub && out.none { it.key == "chk.orgName" }) {
            val names = (listOf(orgName) + Repo.units().flatMap { u -> listOf(u.optJSONObject("name")?.optString("he").orEmpty(), u.optJSONObject("name")?.optString("en").orEmpty()) }).filter { it.length > 2 }
            names.firstOrNull { low.contains(it.lowercase()) }?.let { out.add(Hit("warn", "chk.orgUnit", mapOf("v" to it))) }
        }
        val rank = mapOf("block" to 0, "warn" to 1, "info" to 2)
        return out.sortedBy { rank[it.level] }
    }
}
