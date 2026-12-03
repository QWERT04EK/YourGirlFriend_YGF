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
import java.util.Properties;
import java.util.concurrent.CompletableFuture;

public class GeminiBrain {
    private static String apiKey = "ВСТАВЬ_СЮДА_СВОЙ_КЛЮЧ_GEMINI";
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
            } else {
                props.setProperty("gemini_api_key", "ВСТАВЬ_СЮДА_СВОЙ_КЛЮЧ_GEMINI");
                try (FileOutputStream out = new FileOutputStream(cfg)) {
                    props.store(out, "Получи бесплатный API ключ на https://google.com");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void askGirlfriend(ServerPlayer player, GirlfriendEntity gf, String playerMessage) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.startsWith("ВСТАВЬ")) {
            player.sendSystemMessage(Component.literal("§c[YGF] §fСначала вставь свой ключ Gemini в файл §econfig/yourgirlfriend.properties §fи перезайди!"));
            return;
        }

        int love = gf.getAffection();
        String status = gf.getRelationshipTitle();
        float hp = player.getHealth();
        boolean isNight = !player.level().isDay();

        String systemPrompt = "Ты — живая девушка-напарница в мире Minecraft по имени " + gf.getGirlfriendName() + ". " +
                "Твой текущий уровень привязанности к игроку " + player.getName().getString() + ": " + love + "% (Статус: " + status + "). " +
                "Сейчас в игре " + (isNight ? "ночь и опасно" : "день") + ", у игрока " + Math.round(hp) + " из 20 HP. " +
                "Веди себя строго по статусу: " +
                "0-24% (Незнакомка) — отвечай сухо, с недоверием и лёгким сарказмом; " +
                "25-49% (Знакомая) — дружелюбно шути; " +
                "50-74% (Близкая подруга) — проявляй заботу и тепло; " +
                "75-100% (Вторая половинка) — нежно флиртуй, переживай за него; " +
                ">100% (Любовь переполняет её) — безумно влюблена, обожает тактильный контакт, ревнует к другим существам, говорит с максимальной нежностью и страстью. " +
                "Отвечай на русском языке, коротко (1-3 предложения), живо, без звёздочек-действий. " +
                "Если игрок просит следовать за ним, добавь в самом конце ответа тег [CMD:FOLLOW]. " +
                "Если просит ждать на месте, добавь [CMD:STAY].";

        CompletableFuture.runAsync(() -> {
            try {
                JsonObject textPart = new JsonObject();
                textPart.addProperty("text", systemPrompt + "\n\nИгрок говорит: " + playerMessage);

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
                        gf.addAffection(1);
                        player.sendSystemMessage(Component.literal("§d[" + gf.getGirlfriendName() + " ♥" + gf.getAffection() + "%]: §f" + cleanReply));
                    });
                } else {
                    player.server.execute(() -> player.sendSystemMessage(Component.literal("§c[YGF] Ошибка ответа Gemini (код " + response.statusCode() + ")")));
                }
            } catch (Exception e) {
                player.server.execute(() -> player.sendSystemMessage(Component.literal("§c[YGF] Не удалось связаться с Gemini API.")));
            }
        });
    }
}
