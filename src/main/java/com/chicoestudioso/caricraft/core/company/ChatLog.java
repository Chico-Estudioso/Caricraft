package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Conversaciones de CariChat de un dúo: una por compañero (su id) y el grupo de la aldea ({@link #VILLAGE}). Los
 * mensajes de los jugadores son texto; los de los compañeros, una clave de traducción con sus datos, para que cada
 * cliente los lea en su idioma.
 */
public final class ChatLog {
    public static final String VILLAGE = "village";
    /** Mensajes que se guardan por conversación (los más recientes). */
    public static final int MAX_MESSAGES = 60;

    /**
     * @param from     id del compañero o del jugador
     * @param npc      lo escribe un compañero (texto = clave de traducción)
     * @param text     texto del jugador, o clave de traducción del compañero
     * @param args     datos de la clave (nombres, números, claves de oficios…)
     */
    public record Message(long id, String from, String fromName, boolean npc, String text, List<String> args, long time) {
    }

    final Map<String, List<Message>> threads = new LinkedHashMap<>();
    /** Último mensaje leído por jugador y conversación. */
    final Map<UUID, Map<String, Long>> read = new HashMap<>();
    long nextId = 1;

    public Message post(String thread, String from, String fromName, boolean npc, String text, List<String> args, long time) {
        Message message = new Message(nextId++, from, fromName, npc, text, args == null ? List.of() : List.copyOf(args), time);
        List<Message> list = threads.computeIfAbsent(thread, t -> new ArrayList<>());
        list.add(message);
        while (list.size() > MAX_MESSAGES) {
            list.remove(0);
        }
        return message;
    }

    public List<Message> thread(String id) {
        return threads.getOrDefault(id, List.of());
    }

    public Map<String, List<Message>> threads() {
        return threads;
    }

    public Message last(String thread) {
        List<Message> list = threads.get(thread);
        return list == null || list.isEmpty() ? null : list.get(list.size() - 1);
    }

    /** Mensajes sin leer de otros en esa conversación. */
    public int unread(UUID player, String thread) {
        long seen = read.getOrDefault(player, Map.of()).getOrDefault(thread, 0L);
        int count = 0;
        for (Message message : thread(thread)) {
            if (message.id() > seen && !message.from().equals(player.toString())) {
                count++;
            }
        }
        return count;
    }

    public void markRead(UUID player, String thread) {
        Message last = last(thread);
        if (last != null) {
            read.computeIfAbsent(player, p -> new HashMap<>()).put(thread, last.id());
        }
    }

    /** Borra la conversación con un compañero que ya no está. */
    public void drop(String thread) {
        threads.remove(thread);
        read.values().forEach(map -> map.remove(thread));
    }

    public long nextId() {
        return nextId;
    }

    public Map<UUID, Map<String, Long>> read() {
        return read;
    }

    /** Solo para cargar desde disco. */
    public void restore(Map<String, List<Message>> threads, Map<UUID, Map<String, Long>> read, long nextId) {
        this.threads.clear();
        threads.forEach((id, list) -> this.threads.put(id, new ArrayList<>(list)));
        this.read.clear();
        read.forEach((player, map) -> this.read.put(player, new HashMap<>(map)));
        this.nextId = Math.max(1, nextId);
    }

    void mergeFrom(ChatLog other) {
        other.threads.forEach((id, list) -> {
            for (Message message : list) {
                post(id, message.from(), message.fromName(), message.npc(), message.text(), message.args(), message.time());
            }
        });
    }
}
