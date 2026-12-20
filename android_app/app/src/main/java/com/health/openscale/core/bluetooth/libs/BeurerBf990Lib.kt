/*
 * openScale
 * Copyright (C) 2026 openScale contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.health.openscale.core.bluetooth.libs

/**
 * Parser for the Beurer BF990 private measurement packets on service `0xFFFF`.
 *
 * Standard Weight Scale (`2A9D`) and Body Composition (`2A9C`) packets are handled
 * by StandardWeightProfileHandler. The BF990 also sends Beurer-private indications
 * on `0xFFF5` (extended body composition) and `0xFFF7` (segmental fat & muscle).
 * These functions intentionally stay free of Android dependencies so packets can be
 * asserted in JVM unit tests.
 */
object BeurerBf990Lib {
    data class ExtendedMeasurement(
        val heartRateBpm: Int?,
        val visceralFat: Float?,
        val metabolicAge: Int?,
        val bmrKj: Int?,
        val amrKj: Int?,
        val boneMassKg: Float?,
        val leanBodyMassKg: Float?,
        val proteinMassKg: Float?,
        val muscleMassInclOrganKg: Float?,
        val waterPercent: Float?
    )

    data class SegmentalMeasurement(
        val fatLeftLeg: Float,
        val fatRightLeg: Float,
        val fatLeftArm: Float,
        val fatRightArm: Float,
        val fatTorso: Float,
        val muscleLeftLeg: Float,
        val muscleRightLeg: Float,
        val muscleLeftArm: Float,
        val muscleRightArm: Float,
        val muscleTorso: Float
    )

    fun parseExtendedMeasurement(value: ByteArray): ExtendedMeasurement? {
        if (value.size < 20 || u8(value, 0) != 0x0E) return null

        val hrRaw = u16le(value, 1)
        val visceralRaw = u16le(value, 3)
        val metaAgeRaw = u8(value, 5)
        val bmrRaw = u16le(value, 6)
        val amrRaw = u16le(value, 8)
        val boneRaw = u16le(value, 10)
        val lbmRaw = u16le(value, 12)
        val proteinRaw = u16le(value, 14)
        val muscleOrganRaw = u16le(value, 16)
        val waterRaw = u16le(value, 18)

        return ExtendedMeasurement(
            heartRateBpm = hrRaw.takeIf { it in 1 until 0xFFFF },
            visceralFat = visceralRaw.takeIf { it in 1 until 0xFFFF }?.let { it * 0.1f },
            metabolicAge = metaAgeRaw.takeIf { it in 1 until 0xFF },
            bmrKj = bmrRaw.takeIf { it in 1 until 0xFFFF },
            amrKj = amrRaw.takeIf { it in 1 until 0xFFFF },
            boneMassKg = boneRaw.takeIf { it in 1 until 0xFFFF }?.let { it * 0.005f },
            leanBodyMassKg = lbmRaw.takeIf { it in 1 until 0xFFFF }?.let { it * 0.005f },
            proteinMassKg = proteinRaw.takeIf { it in 1 until 0xFFFF }?.let { it * 0.005f },
            muscleMassInclOrganKg = muscleOrganRaw.takeIf { it in 1 until 0xFFFF }?.let { it * 0.005f },
            waterPercent = waterRaw.takeIf { it in 1 until 0xFFFF }?.let { it * 0.1f }
        )
    }

    fun parseSegmentalMeasurement(value: ByteArray): SegmentalMeasurement? {
        if (value.size < 20) return null
        val values = List(10) { index -> u16le(value, index * 2) * 0.1f }
        return SegmentalMeasurement(
            fatLeftLeg = values[0],
            fatRightLeg = values[1],
            fatLeftArm = values[2],
            fatRightArm = values[3],
            fatTorso = values[4],
            muscleLeftLeg = values[5],
            muscleRightLeg = values[6],
            muscleLeftArm = values[7],
            muscleRightArm = values[8],
            muscleTorso = values[9]
        )
    }

    private fun u8(data: ByteArray, offset: Int): Int =
        data[offset].toInt() and 0xFF

    private fun u16le(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)
}
