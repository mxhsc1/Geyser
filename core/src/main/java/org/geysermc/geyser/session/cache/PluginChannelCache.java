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

package org.geysermc.geyser.session.cache;

import net.kyori.adventure.key.Key;
import org.geysermc.erosion.Constants;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps track of custom payload (plugin message) forwarding for one Bedrock session.
 * <p>
 * Nothing is sent to a Bedrock client until it has announced itself by sending {@link #REGISTER_CHANNEL}.
 * Clients that never do this, such as vanilla Bedrock clients, are not affected.
 */
public final class PluginChannelCache {

    /**
     * Bedrock script message channel a client uses to announce itself and to register channels.
     * The value is a newline separated list of channel ids.
     */
    public static final String REGISTER_CHANNEL = "geyser:register_channels";

    /**
     * The maximum size of a serverbound custom payload in Java Edition.
     */
    public static final int MAX_PAYLOAD_BYTES = 32767;

    /**
     * Namespaces that belong to Geyser, Floodgate, the vanilla protocol or proxies.
     * Messages on these are never forwarded, in either direction.
     */
    private static final Set<String> BLOCKED_NAMESPACES = Set.of(
        "minecraft", "geyser", "floodgate", "erosion", "bungeecord", "velocity"
    );

    private final Set<String> registered = ConcurrentHashMap.newKeySet();
    private volatile boolean announced;

    public static boolean isBlocked(String channel) {
        if (!Key.parseable(channel)) {
            return true;
        }
        return channel.equals(Constants.PLUGIN_MESSAGE) || BLOCKED_NAMESPACES.contains(Key.key(channel).namespace());
    }

    /**
     * Marks the client as able to receive forwarded custom payloads.
     */
    public void announce() {
        announced = true;
    }

    public boolean isAnnounced() {
        return announced;
    }

    /**
     * Registers the requested channels that are not blocked.
     *
     * @return the channels that were not registered before
     */
    public Set<String> register(Collection<String> requested) {
        Set<String> added = new HashSet<>();
        for (String channel : requested) {
            if (!isBlocked(channel) && registered.add(channel)) {
                added.add(channel);
            }
        }
        return added;
    }

    /**
     * @return whether the client may send on this channel
     */
    public boolean isRegistered(String channel) {
        return registered.contains(channel);
    }
}
