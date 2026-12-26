package com.jan.quicktra.presentation.onboarding

/**
 * Something that people hear in another language.
 *
 * @param heard what they would type.
 * @param written how it is really written.
 */
internal data class HeardPhrase(val heard: String, val written: String)

/**
 * In rows, from the top. Low screens only show the first ones, and high screens some of them twice. A
 * phrase should be short enough to fit on a phone. Not translated: they are the example.
 */
internal val HEARD_PHRASES: List<List<HeardPhrase>> = listOf(
    listOf(
        HeardPhrase("kalimera", "καλημέρα"),
        HeardPhrase("obrigadu", "obrigado"),
        HeardPhrase("ni hao", "你好"),
        HeardPhrase("jen dobry", "dzień dobry"),
    ),
    listOf(
        HeardPhrase("arigato", "ありがとう"),
        HeardPhrase("grasias", "gracias"),
        HeardPhrase("marhaba", "مرحبا"),
        HeardPhrase("hey do", "hej då"),
    ),
    listOf(
        HeardPhrase("annyeong", "안녕"),
        HeardPhrase("gratsye", "grazie"),
        HeardPhrase("dobri den", "dobrý den"),
        HeardPhrase("sawadee", "สวัสดี"),
    ),
    listOf(
        HeardPhrase("spasiba", "спасибо"),
        HeardPhrase("sin chao", "xin chào"),
        HeardPhrase("gamarjoba", "გამარჯობა"),
        HeardPhrase("bon zhoor", "bonjour"),
    ),
    listOf(
        HeardPhrase("zhe tem", "je t’aime"),
        HeardPhrase("namaste", "नमस्ते"),
        HeardPhrase("shalom", "שלום"),
        HeardPhrase("gunaydin", "günaydın"),
    ),
    listOf(
        HeardPhrase("danke shon", "danke schön"),
        HeardPhrase("dyakuyu", "дякую"),
        HeardPhrase("konnichiwa", "こんにちは"),
        HeardPhrase("chow", "ciao"),
    ),
    listOf(
        HeardPhrase("oh revwar", "au revoir"),
        HeardPhrase("dhonnobad", "ধন্যবাদ"),
        HeardPhrase("privyet", "привет"),
        HeardPhrase("kosonom", "köszönöm"),
    ),
)
