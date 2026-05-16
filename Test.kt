fun main() {
    val content = ""\"
---
title: Cara Daftar Floq
level: plankton
estimatedTime: 5
---
Pelajari cara daftar akun di Floq.
""\".trimIndent()

    println("Original:\n\")

    val regex = Regex("^---\r?\n(.*?)\r?\n---\r?\n(.*)", RegexOption.DOT_MATCHES_ALL)
    val match = regex.find(content)
    if (match != null) {
        println("Match: " + match.groupValues[1].trim())
    } else {
        println("No match")
    }
}
