/*
 * Copyright (c) 2019-2026 GeyserMC. http://geysermc.org
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 * @author GeyserMC
 * @link https://github.com/GeyserMC/Geyser
 */

package org.geysermc.geyser.translator.protocol.bedrock;

import net.kyori.adventure.key.Key;
import org.cloudburstmc.protocol.bedrock.packet.ScriptMessagePacket;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.session.cache.PluginChannelCache;
import org.geysermc.geyser.translator.protocol.PacketTranslator;
import org.geysermc.geyser.translator.protocol.Translator;
import org.geysermc.geyser.util.MinecraftKey;
import org.geysermc.mcprotocollib.protocol.data.ProtocolState;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundCustomPayloadPacket;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Set;

/**
 * Handles script messages from modded Bedrock clients, which carry custom payloads for the Java server.
 * The packet holds the channel id, and the payload as base64.
 */
@Translator(packet = ScriptMessagePacket.class)
public class BedrockScriptMessageTranslator extends PacketTranslator<ScriptMessagePacket> {

    @Override
    public void translate(GeyserSession session, ScriptMessagePacket packet) {
        if (!session.getGeyser().config().java().sendCustomPackets()) {
            // Vanilla clients do not send this packet, and with forwarding turned off we do not use it either
            session.disconnect("Client tried to send unused packet ScriptMessagePacket!");
            return;
        }

        String channel = packet.getChannel();
        if (PluginChannelCache.REGISTER_CHANNEL.equals(channel)) {
            registerChannels(session, packet.getMessage());
            return;
        }

        if (!session.getPluginChannelCache().isRegistered(channel)) {
            return;
        }

        byte[] data;
        try {
            data = Base64.getDecoder().decode(packet.getMessage());
        } catch (IllegalArgumentException e) {
            session.getGeyser().getLogger().debug("Bedrock client sent invalid base64 on channel " + channel);
            return;
        }

        if (data.length > PluginChannelCache.MAX_PAYLOAD_BYTES) {
            return;
        }

        session.sendDownstreamPacket(new ServerboundCustomPayloadPacket(MinecraftKey.key(channel), data), ProtocolState.GAME);
    }

    private void registerChannels(GeyserSession session, String requested) {
        PluginChannelCache cache = session.getPluginChannelCache();
        cache.announce();

        Set<String> added = cache.register(Arrays.asList(requested.split("\n")));
        if (added.isEmpty()) {
            return;
        }

        // Java Edition clients tell the server which channels they listen on, separated by a null byte
        Key register = MinecraftKey.key("register");
        byte[] data = String.join("\0", added).getBytes(StandardCharsets.UTF_8);
        session.sendDownstreamPacket(new ServerboundCustomPayloadPacket(register, data), ProtocolState.GAME);
    }
}
