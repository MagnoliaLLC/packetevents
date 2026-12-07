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

package com.github.retrooper.packetevents.protocol.chat;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.mapper.AbstractMappedEntity;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.util.mappings.TypesBuilderData;
import com.github.retrooper.packetevents.util.mappings.VersionedRegistry;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

@NullMarked
public final class Parsers {

    private static final VersionedRegistry<Parser> REGISTRY = new VersionedRegistry<>("command_argument_type");
    // minecraft:generic in the 26.4 context_key_set registry
    private static final int GENERIC_CONTEXT_KEY_SET = 1;

    private Parsers() {
    }

    @ApiStatus.Internal
    public static Parser define(String key) {
        return define(key, null, null);
    }

    @ApiStatus.Internal
    public static Parser define(String key, @Nullable Reader reader, @Nullable Writer writer) {
        return REGISTRY.define(key, data -> new Parser(data, reader, writer));
    }

    public static @Nullable Parser getByName(String name) {
        return REGISTRY.getByName(name);
    }

    public static @Nullable Parser getById(ClientVersion version, int id) {
        return REGISTRY.getById(version, id);
    }

    public static List<Parser> getParsers() {
        return new ArrayList<>(REGISTRY.getEntries());
    }

    public static VersionedRegistry<Parser> getRegistry() {
        return REGISTRY;
    }

    /**
     * Replaced with {@link #BOOL} in 26.4.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser BRIGADIER_BOOL = define("brigadier:bool", null, null);
    /**
     * Replaced with {@link #FLOAT} in 26.4.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser BRIGADIER_FLOAT = define("brigadier:float",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                float min = (flags & 0x01) != 0 ? packetWrapper.readFloat() : -Float.MAX_VALUE;
                float max = (flags & 0x02) != 0 ? packetWrapper.readFloat() : Float.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeFloat((float) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeFloat((float) properties.get(2));
            }
    );
    /**
     * Replaced with {@link #DOUBLE} in 26.4.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser BRIGADIER_DOUBLE = define("brigadier:double",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                double min = (flags & 0x01) != 0 ? packetWrapper.readDouble() : -Double.MAX_VALUE;
                double max = (flags & 0x02) != 0 ? packetWrapper.readDouble() : Double.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeDouble((double) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeDouble((double) properties.get(2));
            }
    );
    /**
     * Replaced with {@link #INTEGER} in 26.4.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser BRIGADIER_INTEGER = define("brigadier:integer",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                int min = (flags & 0x01) != 0 ? packetWrapper.readInt() : Integer.MIN_VALUE;
                int max = (flags & 0x02) != 0 ? packetWrapper.readInt() : Integer.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeInt((int) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeInt((int) properties.get(2));
            }
    );
    /**
     * Replaced with {@link #LONG} in 26.4.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser BRIGADIER_LONG = define("brigadier:long",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                long min = (flags & 0x01) != 0 ? packetWrapper.readLong() : Long.MIN_VALUE;
                long max = (flags & 0x02) != 0 ? packetWrapper.readLong() : Long.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeLong((long) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeLong((long) properties.get(2));
            }
    );
    /**
     * Replaced with {@link #GREEDY_STRING}, {@link #QUOTED_STRING} and {@link #WORD} in 26.4.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser BRIGADIER_STRING = define("brigadier:string",
            packetWrapper -> Collections.singletonList(packetWrapper.readVarInt()),
            (packetWrapper, properties) -> packetWrapper.writeVarInt((Integer) properties.get(0))
    );

    public static final Parser ENTITY = define("entity",
            packetWrapper -> Collections.singletonList(packetWrapper.readByte()),
            (packetWrapper, properties) -> packetWrapper.writeByte(((Byte) properties.get(0)).intValue())
    );
    public static final Parser GAME_PROFILE = define("game_profile", null, null);
    public static final Parser BLOCK_POS = define("block_pos", null, null);
    public static final Parser COLUMN_POS = define("column_pos", null, null);
    /**
     * Reads no properties before 26.4, as the vector arguments carried none.
     *
     * @versions 26.4+
     */
    private static final Reader VEC_CENTER_READER = wrapper ->
            wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_4)
                    ? Collections.singletonList(wrapper.readBoolean())
                    : null;
    /**
     * Writes a node built for 26.3 or older as centered, as every vector argument was before 26.4.
     *
     * @versions 26.4+
     */
    private static final Writer VEC_CENTER_WRITER = (wrapper, properties) -> {
        if (wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_4)) {
            wrapper.writeBoolean(properties.isEmpty() || (Boolean) properties.get(0));
        }
    };
    public static final Parser VEC3 = define("vec3", VEC_CENTER_READER, VEC_CENTER_WRITER);
    public static final Parser VEC2 = define("vec2", VEC_CENTER_READER, VEC_CENTER_WRITER);
    public static final Parser BLOCK_STATE = define("block_state", null, null);
    public static final Parser BLOCK_PREDICATE = define("block_predicate", null, null);
    public static final Parser ITEM_STACK = define("item_stack", null, null);
    public static final Parser ITEM_PREDICATE = define("item_predicate", null, null);
    /**
     * @versions -26.1.2
     */
    @ApiStatus.Obsolete
    public static final Parser COLOR = define("color", null, null);
    public static final Parser COMPONENT = define("component", null, null);
    public static final Parser STYLE = define("style", null, null);
    public static final Parser MESSAGE = define("message", null, null);
    public static final Parser NBT_COMPOUND_TAG = define("nbt_compound_tag", null, null);
    @ApiStatus.Obsolete
    public static final Parser NBT = define("nbt", null, null);
    public static final Parser NBT_TAG = define("nbt_tag", null, null);
    public static final Parser NBT_PATH = define("nbt_path", null, null);
    public static final Parser OBJECTIVE = define("objective", null, null);
    public static final Parser OBJECTIVE_CRITERIA = define("objective_criteria", null, null);
    public static final Parser OPERATION = define("operation", null, null);
    public static final Parser PARTICLE = define("particle", null, null);
    public static final Parser ANGLE = define("angle", null, null);
    public static final Parser ROTATION = define("rotation", null, null);
    public static final Parser SCOREBOARD_SLOT = define("scoreboard_slot", null, null);
    public static final Parser SCORE_HOLDER = define("score_holder",
            packetWrapper -> Collections.singletonList(packetWrapper.readByte()),
            (packetWrapper, properties) -> packetWrapper.writeByte(((Byte) properties.get(0)).intValue())
    );
    public static final Parser SWIZZLE = define("swizzle", null, null);
    public static final Parser TEAM = define("team", null, null);
    public static final Parser ITEM_SLOT = define("item_slot", null, null);
    public static final Parser ITEM_SLOTS = define("item_slots", null, null);
    public static final Parser RESOURCE_LOCATION = define("resource_location", null, null);
    public static final Parser MOB_EFFECT = define("mob_effect", null, null);
    public static final Parser FUNCTION = define("function", null, null);
    public static final Parser ENTITY_ANCHOR = define("entity_anchor", null, null);
    public static final Parser INT_RANGE = define("int_range", null, null);
    public static final Parser FLOAT_RANGE = define("float_range", null, null);
    public static final Parser ITEM_ENCHANTMENT = define("item_enchantment", null, null);
    public static final Parser ENTITY_SUMMON = define("entity_summon", null, null);
    public static final Parser DIMENSION = define("dimension", null, null);
    public static final Parser GAMEMODE = define("gamemode", null, null);
    public static final Parser TIME = define("time",
            wrapper -> {
                if (wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_4)) {
                    byte flags = wrapper.readByte();
                    int min = (flags & 0x01) != 0 ? wrapper.readInt() : Integer.MIN_VALUE;
                    int max = (flags & 0x02) != 0 ? wrapper.readInt() : Integer.MAX_VALUE;
                    return Arrays.asList(flags, min, max);
                }
                return Collections.singletonList(wrapper.getServerVersion()
                        .isNewerThanOrEquals(ServerVersion.V_1_19_4) ? wrapper.readInt() : 0);
            },
            (wrapper, properties) -> {
                // 26.3 and older hold the minimum alone, 26.4 its flags, minimum and maximum
                boolean bounded = properties.size() == 3;
                if (wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_4)) {
                    byte flags = bounded ? (byte) properties.get(0) : 0x01;
                    wrapper.writeByte(flags);
                    if ((flags & 0x01) != 0) {
                        wrapper.writeInt(bounded ? (int) properties.get(1) : timeMinimum(properties));
                    }
                    if ((flags & 0x02) != 0) wrapper.writeInt((int) properties.get(2));
                } else if (wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_1_19_4)) {
                    wrapper.writeInt(bounded
                            ? (((byte) properties.get(0) & 0x01) != 0 ? (int) properties.get(1) : 0)
                            : timeMinimum(properties));
                }
            }
    );
    public static final Parser RESOURCE_OR_TAG = define("resource_or_tag",
            packetWrapper -> Collections.singletonList(packetWrapper.readIdentifier()),
            (packetWrapper, properties) -> packetWrapper.writeIdentifier((ResourceLocation) properties.get(0))
    );
    /**
     * Removed in 26.4, use {@link #RESOURCE_OR_TAG} instead.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser RESOURCE_OR_TAG_KEY = define("resource_or_tag_key",
            packetWrapper -> Collections.singletonList(packetWrapper.readIdentifier()),
            (packetWrapper, properties) -> packetWrapper.writeIdentifier((ResourceLocation) properties.get(0))
    );
    public static final Parser RESOURCE = define("resource",
            packetWrapper -> Collections.singletonList(packetWrapper.readIdentifier()),
            (packetWrapper, properties) -> packetWrapper.writeIdentifier((ResourceLocation) properties.get(0))
    );
    /**
     * Removed in 26.4, use {@link #RESOURCE} instead.
     *
     * @versions -26.3
     */
    @ApiStatus.Obsolete
    public static final Parser RESOURCE_KEY = define("resource_key",
            packetWrapper -> Collections.singletonList(packetWrapper.readIdentifier()),
            (packetWrapper, properties) -> packetWrapper.writeIdentifier((ResourceLocation) properties.get(0))
    );
    public static final Parser TEMPLATE_MIRROR = define("template_mirror", null, null);
    public static final Parser TEMPLATE_ROTATION = define("template_rotation", null, null);
    public static final Parser HEIGHTMAP = define("heightmap", null, null);

    private static final Reader CONTEXT_KEY_SET_READER = wrapper ->
            wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_4)
                    ? Collections.singletonList(wrapper.readVarInt())
                    : null;
    // a node built for 26.3 or older takes the generic context key set, as Via gives it
    private static final Writer CONTEXT_KEY_SET_WRITER = (wrapper, properties) -> {
        if (wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_4)) {
            wrapper.writeVarInt(properties.isEmpty() ? GENERIC_CONTEXT_KEY_SET : (Integer) properties.get(0));
        }
    };

    public static final Parser LOOT_TABLE = define("loot_table", CONTEXT_KEY_SET_READER, CONTEXT_KEY_SET_WRITER);
    public static final Parser LOOT_PREDICATE = define("loot_predicate", CONTEXT_KEY_SET_READER, CONTEXT_KEY_SET_WRITER);
    public static final Parser LOOT_MODIFIER = define("loot_modifier", CONTEXT_KEY_SET_READER, CONTEXT_KEY_SET_WRITER);
    public static final Parser UUID = define("uuid", null, null);

    /**
     * @versions 1.21.5+
     */
    public static final Parser RESOURCE_SELECTOR = define("resource_selector",
            wrapper -> Collections.singletonList(wrapper.readIdentifier()),
            (wrapper, value) -> wrapper.writeIdentifier((ResourceLocation) value.get(0))
    );

    /**
     * @versions 1.21.6+
     */
    public static final Parser HEX_COLOR = define("hex_color", null, null);
    /**
     * @versions 1.21.6+
     */
    public static final Parser DIALOG = define("dialog", null, null);

    /**
     * @versions 26.2+
     */
    public static final Parser TEAM_COLOR = define("team_color", null, null);

    /**
     * @versions 26.3+
     */
    public static final Parser CONTEXT_FLOAT_PROVIDER = define("context_float_provider", CONTEXT_KEY_SET_READER, CONTEXT_KEY_SET_WRITER);
    /**
     * @versions 26.3+
     */
    public static final Parser CONTEXT_INT_PROVIDER = define("context_int_provider", CONTEXT_KEY_SET_READER, CONTEXT_KEY_SET_WRITER);
    /**
     * @versions 26.3+
     */
    public static final Parser SLOT_SOURCE = define("slot_source", CONTEXT_KEY_SET_READER, CONTEXT_KEY_SET_WRITER);
    /**
     * @versions 26.3+
     */
    public static final Parser FEATURE = define("feature", null, null);
    /**
     * @versions 26.3+
     */
    public static final Parser SWING_ANIMATION = define("swing_animation", null, null);

    /**
     * @versions 26.4+
     */
    public static final Parser BOOL = define("bool", null, null);
    /**
     * @versions 26.4+
     */
    public static final Parser FLOAT = define("float",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                float min = (flags & 0x01) != 0 ? packetWrapper.readFloat() : -Float.MAX_VALUE;
                float max = (flags & 0x02) != 0 ? packetWrapper.readFloat() : Float.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeFloat((float) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeFloat((float) properties.get(2));
            }
    );
    /**
     * @versions 26.4+
     */
    public static final Parser DOUBLE = define("double",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                double min = (flags & 0x01) != 0 ? packetWrapper.readDouble() : -Double.MAX_VALUE;
                double max = (flags & 0x02) != 0 ? packetWrapper.readDouble() : Double.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeDouble((double) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeDouble((double) properties.get(2));
            }
    );
    /**
     * @versions 26.4+
     */
    public static final Parser INTEGER = define("integer",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                int min = (flags & 0x01) != 0 ? packetWrapper.readInt() : Integer.MIN_VALUE;
                int max = (flags & 0x02) != 0 ? packetWrapper.readInt() : Integer.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeInt((int) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeInt((int) properties.get(2));
            }
    );
    /**
     * @versions 26.4+
     */
    public static final Parser LONG = define("long",
            packetWrapper -> {
                byte flags = packetWrapper.readByte();
                long min = (flags & 0x01) != 0 ? packetWrapper.readLong() : Long.MIN_VALUE;
                long max = (flags & 0x02) != 0 ? packetWrapper.readLong() : Long.MAX_VALUE;
                return Arrays.asList(flags, min, max);
            },
            (packetWrapper, properties) -> {
                byte flags = (byte) properties.get(0);
                packetWrapper.writeByte(flags);
                if ((flags & 0x01) != 0) packetWrapper.writeLong((long) properties.get(1));
                if ((flags & 0x02) != 0) packetWrapper.writeLong((long) properties.get(2));
            }
    );
    /**
     * @versions 26.4+
     */
    public static final Parser GREEDY_STRING = define("greedy_string", null, null);
    /**
     * @versions 26.4+
     */
    public static final Parser QUOTED_STRING = define("quoted_string", null, null);
    /**
     * @versions 26.4+
     */
    public static final Parser WORD = define("word", null, null);
    /**
     * @versions 26.4+
     */
    public static final Parser PATTERN = define("pattern",
            packetWrapper -> Arrays.asList(packetWrapper.readString(),
                    packetWrapper.readOptional(PacketWrapper::readComponent)),
            (packetWrapper, properties) -> {
                packetWrapper.writeString((String) properties.get(0));
                packetWrapper.writeOptional((net.kyori.adventure.text.Component) properties.get(1),
                        PacketWrapper::writeComponent);
            }
    );

    static {
        REGISTRY.unloadMappings();
    }

    private static int timeMinimum(List<Object> properties) {
        return properties.isEmpty() ? 0 : (int) properties.get(0);
    }

    /**
     * Returns the argument a node's parser is written as on the given version: 26.4 replaced
     * the brigadier types with its own and dropped the resource key types, so a node built
     * with either set is written with the other where only that one exists.
     */
    @ApiStatus.Internal
    public static Argument writtenAs(ServerVersion version, Parser parser, @Nullable List<Object> properties) {
        if (version.isNewerThanOrEquals(ServerVersion.V_26_4)) {
            if (parser == BRIGADIER_STRING) {
                int kind = properties == null || properties.isEmpty() ? 1 : (Integer) properties.get(0);
                return new Argument(kind == 0 ? WORD : kind == 2 ? GREEDY_STRING : QUOTED_STRING, null);
            }
            Parser renamed = parser == BRIGADIER_BOOL ? BOOL
                    : parser == BRIGADIER_FLOAT ? FLOAT
                    : parser == BRIGADIER_DOUBLE ? DOUBLE
                    : parser == BRIGADIER_INTEGER ? INTEGER
                    : parser == BRIGADIER_LONG ? LONG
                    : parser == RESOURCE_KEY ? RESOURCE
                    : parser == RESOURCE_OR_TAG_KEY ? RESOURCE_OR_TAG
                    : parser;
            return new Argument(renamed, properties);
        }
        if (parser == WORD || parser == QUOTED_STRING || parser == GREEDY_STRING) {
            int kind = parser == WORD ? 0 : parser == QUOTED_STRING ? 1 : 2;
            return new Argument(BRIGADIER_STRING, Collections.singletonList(kind));
        }
        Parser renamed = parser == BOOL ? BRIGADIER_BOOL
                : parser == FLOAT ? BRIGADIER_FLOAT
                : parser == DOUBLE ? BRIGADIER_DOUBLE
                : parser == INTEGER ? BRIGADIER_INTEGER
                : parser == LONG ? BRIGADIER_LONG
                : parser;
        return new Argument(renamed, properties);
    }

    /**
     * A parser and its properties as a node writes them.
     */
    @ApiStatus.Internal
    public static final class Argument {

        private final Parser parser;
        private final @Nullable List<Object> properties;

        private Argument(Parser parser, @Nullable List<Object> properties) {
            this.parser = parser;
            this.properties = properties;
        }

        public Parser getParser() {
            return this.parser;
        }

        public List<Object> getProperties() {
            return this.properties == null ? Collections.<Object>emptyList() : this.properties;
        }
    }

    /**
     * Reads a parser's properties; answers {@code null} on a version where the parser
     * carries none.
     */
    @FunctionalInterface
    public interface Reader extends Function<PacketWrapper<?>, List<Object>> {
    }

    @FunctionalInterface
    public interface Writer extends BiConsumer<PacketWrapper<?>, List<Object>> {
    }

    public static final class Parser extends AbstractMappedEntity {

        private final @Nullable Reader reader;
        private final @Nullable Writer writer;

        @Deprecated
        public Parser(String name, @Nullable Function<PacketWrapper<?>, List<Object>> read, @Nullable BiConsumer<PacketWrapper<?>, List<Object>> write) {
            this(
                    new TypesBuilderData(new ResourceLocation(name), new int[0]),
                    read == null ? null : read::apply,
                    write == null ? null : write::accept
            );
        }

        @ApiStatus.Internal
        public Parser(@Nullable TypesBuilderData data, @Nullable Reader reader, @Nullable Writer writer) {
            super(data);
            this.reader = reader;
            this.writer = writer;
        }

        public Optional<List<Object>> readProperties(PacketWrapper<?> wrapper) {
            if (this.reader != null) {
                // a reader answers null on a version where the type carries no properties
                return Optional.ofNullable(this.reader.apply(wrapper));
            }
            return Optional.empty();
        }

        public void writeProperties(PacketWrapper<?> wrapper, List<Object> properties) {
            if (this.writer != null) {
                this.writer.accept(wrapper, properties);
            }
        }
    }
}
