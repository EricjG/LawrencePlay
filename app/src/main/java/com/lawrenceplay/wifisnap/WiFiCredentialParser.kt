package com.lawrenceplay.wifisnap

object WiFiCredentialParser {

  private val labelPatterns = listOf(
    Regex("(?i)(?:wifi|wi-fi|ssid|network(?:\\s*name)?|net)\\s*[:=\\-]\\s*(.+)", RegexOption.MULTILINE),
    Regex("(?i)name\\s*[:=\\-]\\s*(.+)", RegexOption.MULTILINE)
  )

  private val passwordPatterns = listOf(
    Regex("(?i)(?:password|pass(?:word)?|pwd|pw|key|wpa)\\s*[:=\\-]\\s*(.+)", RegexOption.MULTILINE),
    Regex("(?i)pass\\s*[:=\\-]\\s*(.+)", RegexOption.MULTILINE)
  )

  private val qrPattern = Regex(
    "WIFI:T:(?:WPA2?|WPA3?)?;S:([^;]+);(?:P:([^;]*);)?",
    RegexOption.IGNORE_CASE
  )

  fun parse(rawText: String): WiFiCredentials? {
    val normalized = rawText
      .replace('\u2018', '\'')
      .replace('\u2019', '\'')
      .replace('\u201C', '"')
      .replace('\u201D', '"')
      .trim()

    val qrMatch = qrPattern.find(normalized)
    if (qrMatch != null) {
      val ssid = unescape(qrMatch.groupValues[1])
      val password = qrMatch.groupValues.getOrNull(2)?.let { unescape(it) } ?: ""
      if (ssid.isNotBlank()) return WiFiCredentials(ssid, password)
    }

    val ssid = findFirst(labelPatterns, normalized)
    val password = findFirst(passwordPatterns, normalized)

    if (ssid != null) {
      return WiFiCredentials(ssid, password ?: "")
    }

    return parseTwoLineFallback(normalized)
  }

  private fun findFirst(patterns: List<Regex>, text: String): String? {
    for (pattern in patterns) {
      val match = pattern.find(text)
      if (match != null) {
        val value = cleanValue(match.groupValues[1])
        if (value.isNotBlank()) return value
      }
    }
    return null
  }

  private fun parseTwoLineFallback(text: String): WiFiCredentials? {
    val lines = text.lines()
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .filterNot { looksLikeLabelOnly(it) }

    if (lines.size < 2) return null

    val ssid = cleanValue(lines[0])
    val password = cleanValue(lines[1])
    if (ssid.isBlank()) return null
    return WiFiCredentials(ssid, password)
  }

  private fun looksLikeLabelOnly(line: String): Boolean {
    return line.matches(Regex("(?i)^(wifi|ssid|network|password|pass|pwd|key)\\s*[:=\\-]?\\s*$"))
  }

  private fun cleanValue(raw: String): String {
    var value = raw.trim()
    if ((value.startsWith('"') && value.endsWith('"')) ||
      (value.startsWith('\'') && value.endsWith('\''))
    ) {
      value = value.substring(1, value.length - 1)
    }
    return value.trim()
  }

  private fun unescape(value: String): String {
    return value
      .replace("\\;", ";")
      .replace("\\:", ":")
      .replace("\\\"", "\"")
      .replace("\\\\", "\\")
  }
}
