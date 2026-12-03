package com.qwert04ek.yourgirlfriend;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.*;

public class GeminiBrain {
    public static String skinUrl = "";
    private static final Random RNG = new Random();
    private static final Map<UUID, String> LAST_REPLY = new HashMap<>();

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
                skinUrl = props.getProperty("skin_url", "").trim();
            } else {
                props.setProperty("skin_url", "");
                try (FileOutputStream out = new FileOutputStream(cfg)) {
                    props.store(out, "Вставь прямую ссылку на PNG-скин 64x64 (или просто положи файл config/yourgirlfriend_skin.png)");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void askGirlfriend(ServerPlayer player, GirlfriendEntity gf, String rawMsg, boolean isSpontaneous) {
        String msg = rawMsg.toLowerCase(Locale.ROOT).trim();
        int love = gf.getAffection();
        String pName = player.getName().getString();
        String gfName = gf.getGirlfriendName();

        // 1. Обработка голосовых команд в чате
        if (!isSpontaneous) {
            if (containsAny(msg, "стой", "жди", "сиди", "останься", "не иди")) {
                gf.setStaying(true);
                sendReply(player, gf, pickByLove(love,
                        "Ладно, постою тут. Только не пропадай надолго.",
                        "Окей, жду тебя здесь! Не скучай без меня.",
                        "Хорошо, буду охранять это место. Возвращайся быстрее!",
                        "Буду ждать тебя тут, " + pName + ". Только возвращайся целым!",
                        "Хорошо, любимый... Я буду стоять здесь и считать секунды до твоего возвращения!"
                ), false);
                return;
            }
            if (containsAny(msg, "за мной", "идем", "идём", "пошли", "рядом", "ко мне")) {
                gf.setStaying(false);
                sendReply(player, gf, pickByLove(love,
                        "Иду-иду, не торопись.",
                        "Уже бегу за тобой! Куда направляемся?",
                        "Конечно, я всегда рядом с тобой!",
                        "С тобой хоть на край света, " + pName + "!",
                        "Ни за что от тебя не отстану! Держи меня за руку, если станет страшно!"
                ), false);
                return;
            }
        }

        // 2. Спонтанные реплики Леры на события мира
        if (isSpontaneous) {
            if (msg.contains("крипер")) {
                sendReply(player, gf, pickByLove(love,
                        "Эй, там крипер шипит! Смотри под ноги!",
                        "Осторожно, крипер рядом! Не взлети на воздух!",
                        pName + ", берегись, крипер сзади! Отойди!",
                        "Любимый, осторожнее! Там крипер, я сейчас прикрою!",
                        "Не смей подходить к нему! Я сама его отвлеку, только береги себя!"
                ), true);
            } else if (msg.contains("мало здоровья")) {
                sendReply(player, gf, pickByLove(love,
                        "Ты весь побитый... Поешь хоть чего-нибудь.",
                        "Эй, у тебя совсем мало сердец! Аккуратнее!",
                        pName + ", ты сильно ранен! Отойди назад, я прикрою!",
                        "Сердце замирает, когда ты так ранен... Пожалуйста, полечись!",
                        "Если с тобой что-то случится, я себе не прощу! Держись за моей спиной!"
                ), true);
            } else if (msg.contains("ночь")) {
                sendReply(player, gf, pickByLove(love,
                        "Темнеет... Надеюсь, у тебя есть факелы.",
                        "Ночь наступила. Сейчас повылезают зомби со скелетами.",
                        "Становится темно, " + pName + ". Давай держаться поближе друг к другу.",
                        "Ночью так жутко... Можно я буду идти совсем рядом с тобой?",
                        "В темноте мне совсем не страшно, пока ты рядом со мной. Обними меня покрепче!"
                ), true);
            }
            return;
        }

        // 3. Живые тематические диалоги по ключевым словам
        String reply;
        if (containsAny(msg, "привет", "хай", "даров", "здравствуй", "ку")) {
            reply = pickByLove(love,
                    "Ну привет. Чего хотел?",
                    "Привет-привет! Как настроение?",
                    "Привет, " + pName + "! Рада тебя видеть!",
                    "Привет, милый! Я уже соскучилась!",
                    "Приветик, моё солнце! Я так ждала, когда ты заговоришь со мной!"
            );
        } else if (containsAny(msg, "как дела", "как ты", "че делаешь", "что делаешь", "настроение")) {
            reply = pickByLove(love,
                    "Нормально. Пытаюсь понять, куда ты меня тащишь.",
                    "Всё супер! Исследую этот кубический мир вместе с тобой.",
                    "Когда ты рядом — настроение всегда отличное!",
                    "Всё прекрасно, ведь я рядом с тобой, " + pName + "!",
                    "Я на седьмом небе от счастья, когда ты рядом и уделяешь мне внимание!"
            );
        } else if (containsAny(msg, "красивая", "милая", "классная", "лучшая", "люблю", "нравишься")) {
            reply = pickByLove(love,
                    "Эм... Спасибо, конечно, но мы едва знакомы.",
                    "Ой, ну скажешь тоже... Приятно слышать!",
                    "Правда так думаешь? Ты заставляешь меня краснеть!",
                    "Я тебя тоже очень люблю, " + pName + "... Ты самый дорогой человек для меня!",
                    "Моя любовь к тебе уже давно переполняет моё сердце! Я готова быть с тобой вечно!"
            );
        } else if (containsAny(msg, "шахт", "алмаз", "руду", "копать", "пещер")) {
            reply = pickByLove(love,
                    "В шахту? Только не забудь кирку и факелы.",
                    "О, идём за алмазами! Я буду светить и прикрывать спину.",
                    "В тёмных пещерах опасно, но вдвоём мы найдём кучу алмазов!",
                    "Пошли в шахту, милый! Все найденные алмазы подарим друг другу!",
                    "Хоть в самую глубокую пещеру, хоть в Незер — с тобой мне везде уютно!"
            );
        } else if (containsAny(msg, "есть", "еда", "голод", "покушать", "торт", "яблок")) {
            reply = pickByLove(love,
                    "Я бы не отказалась от яблока или жареного мяса.",
                    "Кстати да, перекусить перед боем было бы неплохо!",
                    "Если у тебя есть вкусняшки — делись, я поделюсь силами!",
                    "С твоих рук любая еда кажется в сто раз вкуснее!",
                    "Я готова сама кормить тебя самыми лучшими вкусняшками каждый день!"
            );
        } else if (containsAny(msg, "кто ты", "как тебя зовут", "имя")) {
            reply = pickByLove(love,
                    "Я " + gfName + ". Твоя новая напарница, если не будешь обижать.",
                    "Меня зовут " + gfName + "! Приятно познакомиться поближе.",
                    "Я " + gfName + ", твоя верная подруга в этом мире!",
                    "Я твоя " + gfName + ", и я всегда буду на твоей стороне!",
                    "Я твоя навеки, " + pName + "! Твоя " + gfName + ", которая любит тебя больше жизни!"
            );
        } else {
            // Универсальные живые ответы, если фраза нестандартная
            reply = pickRandomByLove(love, pName);
        }

        sendReply(player, gf, reply, false);
    }

    private static void sendReply(ServerPlayer player, GirlfriendEntity gf, String text, boolean isSpontaneous) {
        if (!isSpontaneous) {
            gf.tryGainChatAffection();
        }
        player.sendSystemMessage(Component.literal("§d[" + gf.getGirlfriendName() + " ♥" + gf.getAffection() + "%]: §f" + text));
    }

    private static boolean containsAny(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) return true;
        }
        return false;
    }

    private static String pickByLove(int love, String s1, String s2, String s3, String s4, String s5) {
        if (love > 100) return s5;
        if (love >= 75) return s4;
        if (love >= 50) return s3;
        if (love >= 25) return s2;
        return s1;
    }

    private static String pickRandomByLove(int love, String pName) {
        String[] pool;
        if (love > 100) {
            pool = new String[]{
                    "Мне так хорошо, когда ты просто говоришь со мной, " + pName + "!",
                    "Подойди поближе, я хочу обнять тебя прямо сейчас!",
                    "Знаешь, ни один крипер не посмеет тебя тронуть, пока я рядом!",
                    "Ты даже не представляешь, как сильно я к тебе привязалась..."
            };
        } else if (love >= 75) {
            pool = new String[]{
                    "С тобой так спокойно и весело, " + pName + "!",
                    "Расскажи мне что-нибудь ещё, мне нравится твой голос.",
                    "Я всегда прикрою тебя в любом бою, можешь на меня положиться!",
                    "Давай построим уютный домик только для нас двоих?"
            };
        } else if (love >= 50) {
            pool = new String[]{
                    "Отличная мысль! Я полностью тебя поддерживаю.",
"Слушай, а мы с тобой уже отличная команда!",
"Если вдруг появятся монстры — я сразу вступлю в бой!",
"Рада, что мы путешествуем вместе, " + pName + "."
};
} else if (love >= 25) {
pool = new String[]{
"Хм, звучит интересно! Продолжай.",
"Ну, с тобой хотя бы не скучно бродить по миру.",
"Если найдём цветы или сладости — не забудь про меня!",
"Ладно-ладно, ты вроде неплохой напарник."
};
} else {
pool = new String[]{
"Угу, понятно. Смотри лучше по сторонам, чтобы нас не съели.",
"Я пока присматриваюсь к тебе, не жди слишком многого.",
"Меньше слов — больше дела. Куда мы идём?",
"Странный ты немного, но ладно, посмотрим, что будет дальше."
};
}
return pool[RNG.nextInt(pool.length)];
}
}
