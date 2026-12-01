package net.bogdanastro.hollowbeta;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

/** Существа отвечают на сообщения игрока в чате (по ключевым словам), как «Нулл» в классических хоррор-модах. */
public final class ChatBrain {
    private ChatBrain() {}

    private record Rule(String[] keys, String[] replies, String action) {}

    private static final Rule[] NAMELESS = {
        new Rule(new String[]{"кто ты", "who are you", "ты кто"}, new String[]{"Тот, кого ты не записал.", "Я — то, что осталось, когда ты отвернулся."}, null),
        new Rule(new String[]{"привет", "hello", "hi ", "здравствуй"}, new String[]{"Ты уже здороваешься второй раз.", "Привет. Ты долго шёл."}, null),
        new Rule(new String[]{"уходи", "убирайся", "go away", "leave", "прочь"}, new String[]{"Хорошо."}, "vanish"),
        new Rule(new String[]{"помоги", "помощь", "help"}, new String[]{"Помощи не будет.", "Помогал уже один. Его нет."}, null),
        new Rule(new String[]{"выход", "exit", "портал", "выйти"}, new String[]{"Он был позади. Всегда позади.", "Ты хочешь уйти? Я покажу дверь."}, "entrance"),
        new Rule(new String[]{"не боюсь", "not afraid", "не страшно"}, new String[]{"Это пока."}, "scare"),
        new Rule(new String[]{"null", "нулл", "herobrine", "херобрин"}, new String[]{"Не называй чужие имена в моём мире."}, null),
        new Rule(new String[]{"почему", "why", "зачем"}, new String[]{"Потому что ты был здесь.", "Это всё твоя вина."}, null),
        new Rule(new String[]{"где ты", "where are you"}, new String[]{"За тобой.", "Ближе, чем ты думаешь."}, null),
    };

    private static final Rule[] TESTER = {
        new Rule(new String[]{"кто ты", "who are you"}, new String[]{"Тестировщик. Был им."}, null),
        new Rule(new String[]{"помоги", "help", "помощь"}, new String[]{"Смотри на него. Просто смотри.", "Не отвечай ему. Он читает чат."}, null),
        new Rule(new String[]{"привет", "hello"}, new String[]{"Тише. Он услышит."}, null),
        new Rule(new String[]{"выход", "exit"}, new String[]{"Ищи белую дверь. Не оборачивайся."}, null),
    };

    private static final String[] DEFAULT_NAMELESS = {
        "Я слышу, как ты печатаешь.", "Ты хорошо держишься.", "Продолжай говорить.", "Мне нравится, как звучит твой голос.", "Ты смотришь не туда."
    };

    public static void init() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            try {
                onChat(sender, message.getSignedContent());
            } catch (Throwable ignored) {
            }
        });
    }

    private static List<MobEntity> personas(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        List<MobEntity> out = new ArrayList<>();
        for (MobEntity e : w.getEntitiesByClass(MobEntity.class, new Box(p.getBlockPos()).expand(96), x -> x.hasCustomName())) {
            String n = e.getCustomName().getString();
            if (n.equals("Безымянный") || n.equals("tester_04")) out.add(e);
        }
        return out;
    }

    public static void onChat(ServerPlayerEntity p, String text) {
        HollowConfig cfg = HollowConfig.get();
        if (!cfg.enabled || !cfg.chatReplies || text == null) return;
        String low = text.toLowerCase();
        for (MobEntity e : personas(p)) {
            String name = e.getCustomName().getString();
            boolean nameless = name.equals("Безымянный");
            Rule[] rules = nameless ? NAMELESS : TESTER;
            String reply = null, action = null;
            for (Rule r : rules) {
                for (String k : r.keys()) {
                    if (low.contains(k)) { reply = r.replies()[p.getRandom().nextInt(r.replies().length)]; action = r.action(); break; }
                }
                if (reply != null) break;
            }
            if (reply == null && low.contains(p.getName().getString().toLowerCase())) reply = "Я знаю тебя, " + p.getName().getString() + ".";
            if (reply == null && nameless && p.getRandom().nextInt(3) == 0) reply = DEFAULT_NAMELESS[p.getRandom().nextInt(DEFAULT_NAMELESS.length)];
            if (reply == null) continue;
            final String msg = "<" + name + "> " + reply;
            final String act = action;
            DreadManager.later(25 + p.getRandom().nextInt(40), () -> {
                p.getServer().getPlayerManager().broadcast(Text.literal(msg), false);
                if (act != null && e.isAlive()) {
                    switch (act) {
                        case "vanish" -> { Prim.jump(p, -1, false); e.discard(); }
                        case "scare" -> Prim.spawnKind(p, AnomalyEntity.Kind.SCREAMER, 14, 22, true);
                        case "entrance" -> Entrances.place(p, DimSpecs.ALL[p.getRandom().nextInt(24)]);
                        default -> {}
                    }
                }
            });
            break;
        }
    }
}
