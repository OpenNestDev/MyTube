/*
 * From OpenTune (https://github.com/justshivv/Opentune, commit 46ff8ba), GPL-3.0-or-later.
 * Ported into MyTube, also GPL-3.0; changes are marked "MyTube:".
 */
package com.opentune.playback

/** MyTube: OpenTune's stream description, alone; its PlayerConnection is not ported. */
data class AudioFormatInfo(
    val codec: String?, val bitrateKbps: Int?, val sampleRateHz: Int?, val channels: Int?, val bitDepth: Int? = null,
    /** The stream's own MIME type, e.g. "audio/eac3-joc" for Dolby Atmos in E-AC-3. */
    val mime: String? = null,
)
