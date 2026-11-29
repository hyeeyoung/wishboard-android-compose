package com.hyeeyoung.wishboard.domain.util

/**
 * `#RRGGBB`(불투명) 또는 `#AARRGGBB`(알파가 앞 2자리) 문자열을 ARGB Int로 변환한다.
 * 형식이 맞지 않으면 null을 반환한다.
 */
fun parseArgbColor(color: String?): Int? {
    if (color == null || !color.startsWith("#")) return null
    val hex = color.substring(1)
    if (hex.length != 6 && hex.length != 8) return null
    // toLongOrNull은 부호(+/-)도 받아주므로 16진수 문자만 있는지 먼저 확인한다.
    if (!hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    val value = hex.toLong(16)
    return if (hex.length == 6) (0xFF000000L or value).toInt() else value.toInt()
}
