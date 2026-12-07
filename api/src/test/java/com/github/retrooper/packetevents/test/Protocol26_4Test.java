/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2024 retrooper and contributors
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.github.retrooper.packetevents.test;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.buffer.ByteBufHelper;
import com.github.retrooper.packetevents.netty.buffer.UnpooledByteBufAllocationHelper;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemConsumable;
import com.github.retrooper.packetevents.protocol.entity.sulfurcube.SulfurCubeArchtypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.particle.Particle;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleWaterCurrentDownData;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.sound.Sound;
import com.github.retrooper.packetevents.protocol.sound.Sounds;
import com.github.retrooper.packetevents.protocol.world.biome.Biomes;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.DataPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.PaletteType;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.login.client.WrapperLoginClientEncryptionResponse;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerExplosion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTransfer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.function.Consumer;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The 26.4 encodings a wrapper round trip cannot catch, pinned to the bytes vanilla writes.
 * The biome sections were written by 26.4-rc-1's and 26.3's own {@code PalettedContainer}
 * ({@code Strategy.createForBiomes} over a map of 300 ids), filled with the patterns below.
 */
public class Protocol26_4Test extends BaseDummyAPITest {

    // biomes 3 and 7 checkered per 4x4x4 cell: two bits, a list palette of 3, 0 (the
    // container's default) and 7
    private static final byte[] TWO_BIOMES_26_3 = hex("020303000788228822228822888822882222882288");
    // 260 biomes over 64 cells: nine bits holding network ids directly
    private static final byte[] GLOBAL_BIOMES_26_3 = hex("09084220118080200004c063211048043101468240a0"
            + "1066230d84c16030d44a150a030081b89c2e070681439148641238030762b0d82c742a0f45a1d068f0581c0bc3e0f1f0b"
            + "83c0e000000000000003f");

    @Test
    @DisplayName("26.4 sends a section's biomes per block, with lists to four bits and maps to eight")
    public void testBiomesPerBlock() throws IOException {
        assertSame(PaletteType.BIOME_26_4, PaletteType.getBiomePaletteType(ClientVersion.V_26_4));
        assertSame(PaletteType.BIOME, PaletteType.getBiomePaletteType(ClientVersion.V_26_3));

        assertBiomes(ServerVersion.V_26_4, resource("/biome_section_26_4_two.bin"), 16, Protocol26_4Test::twoBiomes);
        assertBiomes(ServerVersion.V_26_4, resource("/biome_section_26_4_twenty.bin"), 16, Protocol26_4Test::twentyBiomes);
        assertBiomes(ServerVersion.V_26_4, resource("/biome_section_26_4_global.bin"), 16,
                (x, y, z) -> (x * 256 + y * 16 + z) % 260);
    }

    @Test
    @DisplayName("26.3 and older keep sending a section's biomes per 4x4x4 cell")
    public void testBiomesPerCellBefore26_4() {
        assertBiomes(ServerVersion.V_26_3, TWO_BIOMES_26_3, 4, Protocol26_4Test::twoBiomes);
        assertBiomes(ServerVersion.V_26_3, GLOBAL_BIOMES_26_3, 4, (x, y, z) -> (x * 16 + y * 4 + z) % 260);
    }

    @Test
    @DisplayName("the ice caves biome 26.4 adds resolves by id and by its vanilla data")
    public void testIceCaves() {
        assertEquals(27, Biomes.ICE_CAVES.getId(ClientVersion.V_26_4));
        assertEquals(28, Biomes.ICE_SPIKES.getId(ClientVersion.V_26_4));
        assertEquals(27, Biomes.ICE_SPIKES.getId(ClientVersion.V_26_3));
        assertNotNull(Biomes.getRegistry().getByName(ClientVersion.V_26_4, new ResourceLocation("ice_caves")));
    }

    @Test
    @DisplayName("before 26.4 the verify token stays the second array, apart from the shared secret")
    public void testVerifyTokenBefore26_4() {
        WrapperLoginClientEncryptionResponse response =
                new WrapperLoginClientEncryptionResponse(new byte[]{1, 2}, new byte[]{3, 4});
        assertArrayEquals(new byte[]{3, 4}, response.getEncryptedVerifyToken().orElse(null));

        response.setEncryptedVerifyToken(new byte[]{5});
        assertArrayEquals(new byte[]{1, 2}, response.getEncryptedSharedSecret());
        assertArrayEquals(hex("020102" + "0105"), written(ServerVersion.V_26_3, response));
    }

    @Test
    @DisplayName("26.4 refuses to write a key signature of any length but 32 bytes")
    public void testKeySignatureLength() {
        WrapperLoginClientEncryptionResponse response =
                new WrapperLoginClientEncryptionResponse(new byte[]{1}, new byte[31]);
        assertThrows(IllegalStateException.class, () -> written(ServerVersion.V_26_4, response));

        response.setSignature(new byte[32]);
        assertEquals(2 + 32, written(ServerVersion.V_26_4, response).length);
    }

    @Test
    @DisplayName("a transfer read before 26.4 carries an empty property map, which 26.4 writes as none")
    public void testTransferPropertiesBefore26_4() {
        byte[] old = written(ServerVersion.V_26_3, new WrapperPlayServerTransfer("a", 25565));
        WrapperPlayServerTransfer transfer = new WrapperPlayServerTransfer("b", 1);
        transfer.setProperties(null);
        readInto(ServerVersion.V_26_3, old, transfer);

        assertNotNull(transfer.getProperties());
        assertArrayEquals(hex("0161" + "ddc701" + "00"), written(ServerVersion.V_26_4, transfer));
    }

    @Test
    @DisplayName("an explosion without a sound mutes 26.3, and a muted one sends 26.4 no sound")
    public void testExplosionSound() {
        WrapperPlayServerExplosion explosion = new WrapperPlayServerExplosion(new Vector3d(0, 0, 0), null);
        explosion.setExplosionSound(null);
        byte[] old = written(ServerVersion.V_26_3, explosion);
        assertEquals(0, old[old.length - 1], "26.3's play-sound flag off");

        explosion.setExplosionSound(Sounds.ENTITY_GENERIC_EXPLODE);
        explosion.setPlaySound(false);
        WrapperPlayServerExplosion received = new WrapperPlayServerExplosion(new Vector3d(1, 1, 1), null);
        readInto(ServerVersion.V_26_4, written(ServerVersion.V_26_4, explosion), received);
        assertNull(received.getExplosionSoundOrNull());
        assertFalse(received.isPlaySound());
    }

    @Test
    @DisplayName("26.4's current_down and bubble_column_up particles carry a float, which older packets lack")
    public void testWaterParticles() {
        Particle<ParticleWaterCurrentDownData> current =
                new Particle<>(ParticleTypes.CURRENT_DOWN, new ParticleWaterCurrentDownData(0.75f));
        WrapperPlayServerExplosion explosion = new WrapperPlayServerExplosion(new Vector3d(0, 0, 0), null);
        explosion.setParticle(current);
        WrapperPlayServerExplosion received = new WrapperPlayServerExplosion(new Vector3d(1, 1, 1), null);
        readInto(ServerVersion.V_26_4, written(ServerVersion.V_26_4, explosion), received);
        assertEquals(current.getData(), received.getParticleOrNull().getData());

        readInto(ServerVersion.V_26_3, written(ServerVersion.V_26_3, explosion), received);
        assertEquals(ParticleWaterCurrentDownData.LEGACY_RADIUS,
                ((ParticleWaterCurrentDownData) received.getParticle().getData()).getRadius());
    }

    @Test
    @DisplayName("26.4 sends silence as no sound, as it has no intentionally_empty, and older packets as that sentinel")
    public void testSilentSound() {
        ItemConsumable silent = new ItemConsumable(1.6f, ItemConsumable.Animation.EAT, Sounds.INTENTIONALLY_EMPTY,
                true, Collections.emptyList());
        byte[] modern = writtenWith(ServerVersion.V_26_4, wrapper -> ItemConsumable.write(wrapper, silent));
        assertNull(readWith(ServerVersion.V_26_4, modern, ItemConsumable::read).getSound());

        ItemConsumable none = new ItemConsumable(1.6f, ItemConsumable.Animation.EAT, null, true, Collections.emptyList());
        byte[] old = writtenWith(ServerVersion.V_26_3, wrapper -> ItemConsumable.write(wrapper, none));
        assertTrue(Sound.isIntentionallyEmpty(readWith(ServerVersion.V_26_3, old, ItemConsumable::read).getSound()));
    }

    @Test
    @DisplayName("the frostbite is a zombie, and the cold sulfur cube freezes water as vanilla's data says")
    public void testFrostbiteAndColdCube() {
        assertTrue(EntityTypes.FROSTBITE.isInstanceOf(EntityTypes.ZOMBIE));
        assertEquals(1, SulfurCubeArchtypes.COLD.getLocationBasedEffects().size());
        assertTrue(SulfurCubeArchtypes.HOT.getLocationBasedEffects().isEmpty());
    }

    private static int twoBiomes(int x, int y, int z) {
        return ((x + y + z) & 1) == 0 ? 3 : 7;
    }

    private static int twentyBiomes(int x, int y, int z) {
        return 10 + (x * 7 + y * 3 + z) % 20;
    }

    private static void assertBiomes(ServerVersion version, byte[] bytes, int side, Pattern pattern) {
        DataPalette palette = read(version, bytes, PaletteType.getBiomePaletteType(version.toClientVersion())::read);
        for (int y = 0; y < side; y++) {
            for (int z = 0; z < side; z++) {
                for (int x = 0; x < side; x++) {
                    assertEquals(pattern.at(x, y, z), palette.get(x, y, z), "biome at " + x + ", " + y + ", " + z);
                }
            }
        }
        assertArrayEquals(bytes, write(version, palette), "written back as vanilla wrote it");
    }

    private static <T> T read(ServerVersion version, byte[] bytes, Function<PacketWrapper<?>, T> reader) {
        Object buffer = UnpooledByteBufAllocationHelper.buffer();
        try {
            ByteBufHelper.writeBytes(buffer, bytes);
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, version);
            T value = reader.apply(wrapper);
            assertEquals(bytes.length, ByteBufHelper.readerIndex(buffer), "every byte read");
            return value;
        } finally {
            ByteBufHelper.release(buffer);
        }
    }

    private static byte[] write(ServerVersion version, DataPalette palette) {
        Object buffer = UnpooledByteBufAllocationHelper.buffer();
        try {
            PaletteType.write(PacketWrapper.createUniversalPacketWrapper(buffer, version), palette);
            return ByteBufHelper.copyBytes(buffer);
        } finally {
            ByteBufHelper.release(buffer);
        }
    }

    private static byte[] written(ServerVersion version, PacketWrapper<?> wrapper) {
        Object buffer = UnpooledByteBufAllocationHelper.buffer();
        try {
            wrapper.setServerVersion(version);
            wrapper.setBuffer(buffer);
            wrapper.write();
            return ByteBufHelper.copyBytes(buffer);
        } finally {
            ByteBufHelper.release(buffer);
        }
    }

    private static void readInto(ServerVersion version, byte[] bytes, PacketWrapper<?> wrapper) {
        Object buffer = UnpooledByteBufAllocationHelper.buffer();
        try {
            ByteBufHelper.writeBytes(buffer, bytes);
            wrapper.setServerVersion(version);
            wrapper.setBuffer(buffer);
            wrapper.read();
            assertEquals(0, ByteBufHelper.readableBytes(buffer), "every byte read");
        } finally {
            ByteBufHelper.release(buffer);
        }
    }

    private static byte[] writtenWith(ServerVersion version, Consumer<PacketWrapper<?>> writer) {
        Object buffer = UnpooledByteBufAllocationHelper.buffer();
        try {
            writer.accept(PacketWrapper.createUniversalPacketWrapper(buffer, version));
            return ByteBufHelper.copyBytes(buffer);
        } finally {
            ByteBufHelper.release(buffer);
        }
    }

    private static <T> T readWith(ServerVersion version, byte[] bytes, Function<PacketWrapper<?>, T> reader) {
        return read(version, bytes, reader);
    }

    private static byte[] resource(String path) throws IOException {
        try (InputStream stream = Protocol26_4Test.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            for (int read; (read = stream.read(chunk)) != -1; ) {
                bytes.write(chunk, 0, read);
            }
            return bytes.toByteArray();
        }
    }

    private static byte[] hex(String hex) {
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }

    @FunctionalInterface
    private interface Pattern {

        int at(int x, int y, int z);
    }
}
