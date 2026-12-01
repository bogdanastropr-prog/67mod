package net.bogdanastro.hollowbeta.client;

import java.util.List;

import net.bogdanastro.hollowbeta.HollowConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** Дисклеймер при первом появлении в мире: предупреждение, согласие на взаимодействие с ПК, отказ от ответственности. */
public class DisclaimerScreen extends Screen {
    private static final String TEXT =
            "ВНИМАНИЕ — ПРОЧТИ ДО КОНЦА\n\n"
            + "Hollow Beta — жёсткий хоррор-мод. Он содержит:\n"
            + "• ГРОМКИЕ ЗВУКИ: резкие крики, удары и музыку на полной громкости. Убавь громкость и сними наушники, если у тебя слабые нервы или слух;\n"
            + "• РЕЗКИЕ СКРИМЕРЫ: внезапные пугающие картинки на весь экран;\n"
            + "• ВСПЫШКИ, мерцание, помехи и смену цвета экрана — не играй при светочувствительной эпилепсии или включи «Меньше вспышек»;\n"
            + "• страшные существа, которые внезапно появляются, и «кик из мира» после одного из сценариев;\n"
            + "• ВЗАИМОДЕЙСТВИЕ С КОМПЬЮТЕРОМ (см. ниже).\n"
            + "Не рекомендуется лицам младше 16 лет, людям с заболеваниями сердца и тревожными расстройствами.\n\n"
            + "ВЗАИМОДЕЙСТВИЕ С КОМПЬЮТЕРОМ\n"
            + "Если ты согласишься, во время игры мод сможет:\n"
            + "• создавать на рабочем столе папку HOLLOW_BETA с подпапками и .txt-записками (не больше 15 файлов);\n"
            + "• открывать эти записки в Блокноте;\n"
            + "• временно менять обои рабочего стола (только Windows) — оригинал сохраняется и возвращается при выходе из игры;\n"
            + "• показывать поддельные окна «ошибок», подавать системный сигнал, трясти окно игры и менять его заголовок;\n"
            + "• показывать в записках имя пользователя Windows и текущее время.\n"
            + "Мод НЕ удаляет и НЕ изменяет твои файлы, НЕ читает документы, НЕ собирает и НЕ отправляет данные в интернет и ничего не устанавливает. "
            + "Всё созданное убирается командой /hbpc cleanup.\n\n"
            + "ВЗАИМОДЕЙСТВИЕ С КОМПЬЮТЕРОМ МОЖНО ОТКЛЮЧИТЬ в любой момент: кнопкой «Играть без ПК» ниже, "
            + "в «Настройки Hollow Beta» → «Компьютер» или командой /hbpc off. Игра при этом остаётся такой же страшной.\n\n"
            + "ОТКАЗ ОТ ОТВЕТСТВЕННОСТИ\n"
            + "Мод предоставляется «как есть», без каких-либо гарантий. Автор (BogdanAstro) и разработчики не несут ответственности "
            + "за любой прямой или косвенный ущерб, потерю данных, сбои системы, повреждение слуха, психологический дискомфорт, испуг или иные последствия использования мода. "
            + "Нажимая «Принимаю», ты подтверждаешь, что тебе исполнилось 16 лет, понимаешь написанное выше и используешь мод на свой риск. "
            + "Это неофициальный мод, он не связан с Mojang Studios и Microsoft.\n\n"
            + "Все эти параметры можно изменить: Настройки Hollow Beta.\n\n"
            + "By BogdanAstro";

    private int countdown = 8 * 20;
    private int scroll = 0;
    private List<OrderedText> lines;
    private ButtonWidget accept, decline, quit;

    public DisclaimerScreen() {
        super(Text.literal("Предупреждение"));
    }

    @Override
    protected void init() {
        int bw = Math.min(200, (width - 40) / 3 - 4);
        int y = height - 28;
        int x0 = width / 2 - (bw * 3 + 8) / 2;
        accept = ButtonWidget.builder(Text.literal("Принимаю"), b -> finish(true)).dimensions(x0, y, bw, 20).build();
        decline = ButtonWidget.builder(Text.literal("Играть без ПК"), b -> finish(false)).dimensions(x0 + bw + 4, y, bw, 20).build();
        quit = ButtonWidget.builder(Text.literal("Выйти из мира"), b -> leave()).dimensions(x0 + (bw + 4) * 2, y, bw, 20).build();
        accept.active = decline.active = countdown <= 0;
        addDrawableChild(accept);
        addDrawableChild(decline);
        addDrawableChild(quit);
        lines = textRenderer.wrapLines(Text.literal(TEXT), Math.min(width - 40, 420));
    }

    private void finish(boolean consent) {
        HollowConfig c = HollowConfig.get();
        c.disclaimerShown = true;
        c.pcConsent = consent;
        c.save();
        close();
    }

    private void leave() {
        if (client != null && client.world != null) {
            boolean sp = client.isInSingleplayer();
            client.world.disconnect();
            if (sp) client.disconnect(new MessageScreen(Text.translatable("menu.savingLevel")));
            else client.disconnect();
            client.setScreen(new TitleScreen());
        }
    }

    @Override
    public void tick() {
        if (countdown > 0) {
            countdown--;
            if (countdown == 0) accept.active = decline.active = true;
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (amount * 12)));
        return true;
    }

    private int maxScroll() {
        return Math.max(0, lines.size() * 10 - (height - 90));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xF0050505);
        int pw = Math.min(width - 20, 440);
        int x = width / 2 - pw / 2;
        ctx.fill(x - 4, 14, x + pw + 4, height - 36, 0xFF101012);
        ctx.drawBorder(x - 4, 14, pw + 8, height - 50, 0xFF661515);
        ctx.drawCenteredTextWithShadow(textRenderer, "! HOLLOW BETA — ПРЕДУПРЕЖДЕНИЕ", width / 2, 20, 0xFFCC2222);
        ctx.enableScissor(x, 34, x + pw, height - 40);
        int y = 36 - scroll;
        for (OrderedText l : lines) {
            ctx.drawTextWithShadow(textRenderer, l, x + 6, y, 0xFFD0D0D0);
            y += 10;
        }
        ctx.disableScissor();
        if (maxScroll() > 0) ctx.drawTextWithShadow(textRenderer, "колесо мыши — прокрутка", x + pw - 120, height - 48, 0xFF707070);
        if (countdown > 0) {
            String t = "Кнопки станут доступны через " + (countdown / 20 + 1) + " с";
            ctx.drawCenteredTextWithShadow(textRenderer, t, width / 2, height - 46 - 0, 0xFF9A9A9A);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }
}
