package com.qwert04ek.yourgirlfriend;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class GeminiBrain {
    private static String apiKey = "ВСТАВЬ_СЮДА_СВОЙ_КЛЮЧ_GEMINI";
    public static String skinUrl = "";
    private static final Map<UUID, List<String>> CHAT_MEMORY = new HashMap<>();

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static void loadConfig() {
        try {
            File configDir = new File("config");
            if (!configDir.exists()) configDir.mkdirs();
            File cfg = new File(configDir, "yourgirlfriend.properties");
            Properties props = new Properties();
            if (cfg.exists()) {
                try (FileInputStream in = new FileInputStream(cfg)) {
                    props.load(in);
                }
                apiKey = props.getProperty("gemini_api_key", apiKey).trim();
                skinUrl = props.getProperty("skin_url", "").trim();
            } else {
                props.setProperty("gemini_api_key", "ВСТАВЬ_СЮДА_СВОЙ_КЛЮЧ_GEMINI");
                props.setProperty("skin_url", "");
                try (FileOutputStream out = new FileOutputStream(cfg)) {
                    props.store(out, "Вставь ключ Gemini (https://google.com) и прямую ссылку на PNG-скин 64x64 (или положи файл config/yourgirlfriend_skin.png)");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void askGirlfriend(ServerPlayer player, GirlfriendEntity gf, String playerMessage, boolean isSpontaneous) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.startsWith("ВСТАВЬ")) {
            if (!isSpontaneous) {
                player.sendSystemMessage(Component.literal("§c[YGF] §fВставь свой ключ Gemini в §econfig/yourgirlfriend.properties §fи перезайди в мир!"));
            }
            return;
        }

        int love = gf.getAffection();
        String status = gf.getRelationshipTitle();
        float hp = player.getHealth();
        boolean isNight = !player.level().isDay();

        List<String> history = CHAT_MEMORY.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
        String historyBlock = history.isEmpty() ? "Нет предыдущих сообщений." : String.join("\n", history);

        String systemPrompt = "Ты — живая девушка-напарница в Minecraft по имени " + gf.getGirlfriendName() + ". " +
                "Ты ведёшь себя как настоящий живой игрок: у тебя есть эмоции, характер и память. " +
                "Уровень привязанности к игроку " + player.getName().getString() + ": " + love + "% (Статус: " + status + "). " +
                "Обстановка: сейчас " + (isNight ? "тёмная ночь, вокруг монстры" : "день") + ", здоровье игрока: " + Math.round(hp) + "/20 HP, твоё здоровье: " + Math.round(gf.getHealth()) + "/40 HP. " +
                "Характер по статусу: " +
                "0-24% (Незнакомка) — осторожная, отвечает с лёгким сарказмом и недоверием, не любит фамильярности; " +
                "25-49% (Знакомая) — начинает привыкать, шутит, ценит помощь в бою; " +
                "50-74% (Близкая подруга) — тёплая, искренняя, заботится и поддерживает; " +
                "75-100% (Вторая половинка) — нежно флиртует, переживает за игрока, рада быть рядом; " +
                ">100% (Любовь переполняет её) — безумно влюблена, обожает тактильный контакт, ревнует, проявляет максимум нежности и инициативы. " +
                "История недавнего диалога:\n" + historyBlock + "\n\n" +
                "Отвечай на русском языке, коротко (1-2 живых предложения), как реальный человек в игровом чате, без звёздочек-действий. " +
                "Если игрок просит идти за ним — добавь в конце [CMD:FOLLOW]. Если просит ждать — [CMD:STAY].";

        String userPrompt = isSpontaneous
                ? ("Событие в игре (скажи сама от себя короткую живую реплику): " + playerMessage)
                : ("Игрок пишет тебе: " + playerMessage);

        CompletableFuture.runAsync(() -> {
            try {
                JsonObject textPart = new JsonObject();
                textPart.addProperty("text", systemPrompt + "\n" + userPrompt);

                JsonArray parts = new JsonArray();
                parts.add(textPart);

                JsonObject content = new JsonObject();
                content.add("parts", parts);

                JsonArray contents = new JsonArray();
                contents.add(content);

                JsonObject payload = new JsonObject();
                payload.add("contents", contents);

                String url = "https://googleapis.com" + apiKey;
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                    String reply = json.getAsJsonArray("candidates")
                            .get(0).getAsJsonObject()
                            .getAsJsonObject("content")
                            .getAsJsonArray("parts")
                            .get(0).getAsJsonObject()
                            .get("text").getAsString().trim();

                    player.server.execute(() -> {
                        String cleanReply = reply;
                        if (cleanReply.contains("[CMD:FOLLOW]")) {
                            gf.setStaying(false);
                            cleanReply = cleanReply.replace("[CMD:FOLLOW]", "").trim();
                        }
                        if (cleanReply.contains("[CMD:STAY]")) {
                            gf.setStaying(true);
                            cleanReply = cleanReply.replace("[CMD:STAY]", "").trim();
                        }

                        if (!isSpontaneous) {
                            history.add("Игрок: " + playerMessage);
                            gf.tryGainChatAffection();
                        }
                        history.add(gf.getGirlfriendName() + ": " + cleanReply);
                        while (history.size() > 8) history.remove(0);

                        player.sendSystemMessage(Component.literal("§d[" + gf.getGirlfriendName() + " ♥" + gf.getAffection() + "%]: §f" + cleanReply));
                    });
                } else if (!isSpontaneous) {
                    player.server.execute(() -> player.sendSystemMessage(Component.literal("§c[YGF] Ошибка ответа Gemini (код " + response.statusCode() + ")")));
                }
            } catch (Exception e) {
                if (!isSpontaneous) {
                    player.server.execute(() -> player.sendSystemMessage(Component.literal("§c[YGF] Не удалось связаться с Gemini API.")));
                }
            }
        });
    }
}
