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

import com.google.common.truth.Truth.assertThat
import com.health.openscale.core.bluetooth.ScaleCatalog.hex
import org.junit.Test

/**
 * Tests for the Beurer BF990 private extended and segmental decoders.
 */
class BeurerBf990LibTest {

    @Test
    fun `decodes extended measurement packet`() {
        // Synthetic example:
        // header=0x0E, HR=68 (0x0044), visceral=6.5 (65=0x0041), metaAge=28 (0x1C),
        // BMR=7000 kJ (0x1B58), AMR=11000 kJ (0x2AF8), bone=3.00 kg (600=0x0258),
        // LBM=60.00 kg (12000=0x2EE0), protein=14.50 kg (2900=0x0B54),
        // muscleInclOrgan=42.00 kg (8400=0x20D0), water=58.0% (580=0x0244)
        val decoded = BeurerBf990Lib.parseExtendedMeasurement(
            hex("0E 44 00 41 00 1C 58 1B F8 2A 58 02 E0 2E 54 0B D0 20 44 02")
        )

        assertThat(decoded).isNotNull()
        with(decoded!!) {
            assertThat(heartRateBpm).isEqualTo(68)
            assertThat(visceralFat).isWithin(1e-4f).of(6.5f)
            assertThat(metabolicAge).isEqualTo(28)
            assertThat(bmrKj).isEqualTo(7000)
            assertThat(amrKj).isEqualTo(11000)
            assertThat(boneMassKg).isWithin(1e-4f).of(3.00f)
            assertThat(leanBodyMassKg).isWithin(1e-4f).of(60.00f)
            assertThat(proteinMassKg).isWithin(1e-4f).of(14.50f)
            assertThat(muscleMassInclOrganKg).isWithin(1e-4f).of(42.00f)
            assertThat(waterPercent).isWithin(1e-4f).of(58.0f)
        }
    }

    @Test
    fun `decodes weight-only extended packet with unavailable BIA fields`() {
        val decoded = BeurerBf990Lib.parseExtendedMeasurement(
            hex("0E FF FF 00 00 00 58 1B F8 2A 00 00 00 00 00 00 00 00 00 00")
        )

        assertThat(decoded).isNotNull()
        with(decoded!!) {
            assertThat(heartRateBpm).isNull()
            assertThat(visceralFat).isNull()
            assertThat(metabolicAge).isNull()
            assertThat(bmrKj).isEqualTo(7000)
            assertThat(amrKj).isEqualTo(11000)
            assertThat(boneMassKg).isNull()
            assertThat(leanBodyMassKg).isNull()
            assertThat(proteinMassKg).isNull()
            assertThat(muscleMassInclOrganKg).isNull()
            assertThat(waterPercent).isNull()
        }
    }

    @Test
    fun `decodes segmental fat and muscle packet`() {
        // Synthetic example:
        // Fat: L.Leg=21.0% (210=0x00D2), R.Leg=21.5% (215=0x00D7),
        //      L.Arm=18.0% (180=0x00B4), R.Arm=18.5% (185=0x00B9), Torso=20.0% (200=0x00C8)
        // Muscle: L.Leg=35.0% (350=0x015E), R.Leg=35.5% (355=0x0163),
        //         L.Arm=45.0% (450=0x01C2), R.Arm=45.5% (455=0x01C7), Torso=40.0% (400=0x0190)
        val decoded = BeurerBf990Lib.parseSegmentalMeasurement(
            hex("D2 00 D7 00 B4 00 B9 00 C8 00 5E 01 63 01 C2 01 C7 01 90 01")
        )

        assertThat(decoded).isNotNull()
        with(decoded!!) {
            assertThat(fatLeftLeg).isWithin(1e-4f).of(21.0f)
            assertThat(fatRightLeg).isWithin(1e-4f).of(21.5f)
            assertThat(fatLeftArm).isWithin(1e-4f).of(18.0f)
            assertThat(fatRightArm).isWithin(1e-4f).of(18.5f)
            assertThat(fatTorso).isWithin(1e-4f).of(20.0f)
            assertThat(muscleLeftLeg).isWithin(1e-4f).of(35.0f)
            assertThat(muscleRightLeg).isWithin(1e-4f).of(35.5f)
            assertThat(muscleLeftArm).isWithin(1e-4f).of(45.0f)
            assertThat(muscleRightArm).isWithin(1e-4f).of(45.5f)
            assertThat(muscleTorso).isWithin(1e-4f).of(40.0f)
        }
    }

    @Test
    fun `rejects short or invalid packets`() {
        assertThat(BeurerBf990Lib.parseExtendedMeasurement(ByteArray(19))).isNull()
        assertThat(BeurerBf990Lib.parseExtendedMeasurement(
            hex("00 44 00 41 00 1C 58 1B F8 2A 58 02 E0 2E 54 0B D0 20 44 02")
        )).isNull()
        assertThat(BeurerBf990Lib.parseSegmentalMeasurement(ByteArray(19))).isNull()
    }
}
