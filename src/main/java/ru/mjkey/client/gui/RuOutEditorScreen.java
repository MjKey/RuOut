package ru.mjkey.client.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.mjkey.config.CustomTranslationManager;

import java.util.Map;

public class RuOutEditorScreen extends Screen {
    private final Screen parentScreen;
    private EditBox searchBox;
    private TranslationList list;
    private EditBox editBox;
    private Button saveEntryBtn;
    private Button resetEntryBtn;
    private TranslationEntry selectedEntry;

    public RuOutEditorScreen(Screen parentScreen) {
        super(Component.literal("Редактор перевода Draftout"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        super.init();

        int pad = 12;
        int topY = 22;

        // Search box at top
        this.searchBox = new EditBox(this.font, pad, topY, this.width - pad * 2, 20, Component.literal("Поиск..."));
        this.searchBox.setHint(Component.literal("Поиск по ключу, EN или RU тексту...").withStyle(ChatFormatting.GRAY));
        this.searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(this.searchBox);

        // List in middle
        int listY = topY + 24;
        int bottomSectionHeight = 96;
        int listHeight = this.height - listY - bottomSectionHeight;
        int itemHeight = 36;

        this.list = new TranslationList(this.minecraft, this.width - pad * 2, listHeight, listY, itemHeight);
        this.list.setX(pad);
        this.addRenderableWidget(this.list);

        // Bottom editing area
        int bottomY = this.height - bottomSectionHeight + 2;
        this.editBox = new EditBox(this.font, pad, bottomY + 16, this.width - pad * 2 - 180, 20, Component.literal("Перевод"));
        this.editBox.setMaxLength(2048);
        this.editBox.setHint(Component.literal("Введите перевод (используйте \\n для переноса строки)...").withStyle(ChatFormatting.GRAY));
        this.addRenderableWidget(this.editBox);

        this.saveEntryBtn = Button.builder(Component.literal("Сохранить"), btn -> saveCurrentEntry())
                .bounds(this.width - pad - 175, bottomY + 16, 85, 20)
                .build();
        this.addRenderableWidget(this.saveEntryBtn);

        this.resetEntryBtn = Button.builder(Component.literal("Сбросить"), btn -> resetCurrentEntry())
                .bounds(this.width - pad - 85, bottomY + 16, 85, 20)
                .build();
        this.addRenderableWidget(this.resetEntryBtn);

        // Action buttons at very bottom
        int actionBtnY = this.height - 24;
        this.addRenderableWidget(Button.builder(Component.literal("Сбросить ВСЁ"), btn -> resetAllEntries())
                .bounds(pad, actionBtnY, 110, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Готово"), btn -> this.onClose())
                .bounds(this.width - pad - 100, actionBtnY, 100, 20)
                .build());

        populateList("");
        updateEditingControls();
    }

    private void onSearchChanged(String query) {
        populateList(query);
    }

    private void populateList(String query) {
        this.list.clear();
        String q = query.trim().toLowerCase();

        for (Map.Entry<String, String> entry : CustomTranslationManager.DEFAULT_RU.entrySet()) {
            String key = entry.getKey();
            String defaultRu = entry.getValue();
            String defaultEn = CustomTranslationManager.DEFAULT_EN.getOrDefault(key, "");
            String custom = CustomTranslationManager.CUSTOM_TRANSLATIONS.get(key);

            if (q.isEmpty() || key.toLowerCase().contains(q) || defaultRu.toLowerCase().contains(q) || defaultEn.toLowerCase().contains(q) || (custom != null && custom.toLowerCase().contains(q))) {
                this.list.add(new TranslationEntry(key, defaultEn, defaultRu));
            }
        }

        this.list.setScrollAmount(0);

        if (this.selectedEntry != null) {
            for (TranslationEntry e : this.list.children()) {
                if (e.key.equals(this.selectedEntry.key)) {
                    this.list.setSelected(e);
                    break;
                }
            }
        }
    }

    private void selectEntry(TranslationEntry entry) {
        this.selectedEntry = entry;
        this.list.setSelected(entry);
        if (entry != null) {
            String eff = CustomTranslationManager.getEffectiveTranslation(entry.key);
            // Replace literal newlines with readable \n for editing
            this.editBox.setValue(eff.replace("\n", "\\n"));
        } else {
            this.editBox.setValue("");
        }
        updateEditingControls();
    }

    private void updateEditingControls() {
        boolean hasSelection = (this.selectedEntry != null);
        this.editBox.setEditable(hasSelection);
        this.saveEntryBtn.active = hasSelection;
        this.resetEntryBtn.active = hasSelection && CustomTranslationManager.CUSTOM_TRANSLATIONS.containsKey(this.selectedEntry.key);
    }

    private void saveCurrentEntry() {
        if (this.selectedEntry != null) {
            String input = this.editBox.getValue().trim();
            // Convert \n string to actual newline byte
            String formatted = input.replace("\\n", "\n");
            CustomTranslationManager.setTranslation(this.selectedEntry.key, formatted);
            updateEditingControls();
        }
    }

    private void resetCurrentEntry() {
        if (this.selectedEntry != null) {
            CustomTranslationManager.resetTranslation(this.selectedEntry.key);
            String eff = CustomTranslationManager.getEffectiveTranslation(this.selectedEntry.key);
            this.editBox.setValue(eff.replace("\n", "\\n"));
            updateEditingControls();
        }
    }

    private void resetAllEntries() {
        CustomTranslationManager.resetAll();
        if (this.selectedEntry != null) {
            String eff = CustomTranslationManager.getEffectiveTranslation(this.selectedEntry.key);
            this.editBox.setValue(eff.replace("\n", "\\n"));
        }
        updateEditingControls();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Pressing Enter in the edit box saves the string
        if (event.key() == 257 || event.key() == 335) {
            if (this.editBox.isFocused() && this.selectedEntry != null) {
                saveCurrentEntry();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parentScreen);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.extractMenuBackground(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.centeredText(this.font, Component.literal("Редактор перевода Draftout").withStyle(ChatFormatting.BOLD, ChatFormatting.WHITE), this.width / 2, 6, 0xFFFFFFFF);

        int bottomY = this.height - 96 + 2;
        if (this.selectedEntry != null) {
            graphics.text(this.font, Component.literal("Ключ: " + this.selectedEntry.key).withStyle(ChatFormatting.AQUA), 12, bottomY + 2, 0xFF55FFFF);

            // Placeholder & newline helper hint
            boolean hasPlaceholder = this.selectedEntry.defaultEn.contains("%s") || this.selectedEntry.defaultEn.contains("%d") || this.selectedEntry.defaultEn.contains("%1$s") || this.selectedEntry.defaultEn.contains("%2$s");
            boolean hasNewline = this.selectedEntry.defaultEn.contains("\n");

            if (hasPlaceholder && hasNewline) {
                graphics.text(this.font, Component.literal("💡 %s — подстановочный знак (не удаляйте). Для переноса строки вводите \\n").withStyle(ChatFormatting.YELLOW), 12, bottomY + 38, 0xFFFFFF55);
            } else if (hasPlaceholder) {
                graphics.text(this.font, Component.literal("💡 %s — подстановочный знак (клавиша, имя или число). Обязательно сохраняйте его!").withStyle(ChatFormatting.YELLOW), 12, bottomY + 38, 0xFFFFFF55);
            } else if (hasNewline) {
                graphics.text(this.font, Component.literal("💡 В этой строке есть перенос. Используйте \\n для новой строки.").withStyle(ChatFormatting.YELLOW), 12, bottomY + 38, 0xFFFFFF55);
            }
        } else {
            graphics.text(this.font, Component.literal("Выберите строку из списка выше для редактирования").withStyle(ChatFormatting.GRAY), 12, bottomY + 2, 0xFFAAAAAA);
        }
    }

    public class TranslationList extends ObjectSelectionList<TranslationEntry> {
        public TranslationList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
            super(minecraft, width, height, y, itemHeight);
        }

        public void clear() {
            this.clearEntries();
        }

        public void add(TranslationEntry entry) {
            this.addEntry(entry);
        }

        @Override
        public int getRowWidth() {
            return this.width - 24;
        }
    }

    public class TranslationEntry extends ObjectSelectionList.Entry<TranslationEntry> {
        public final String key;
        public final String defaultEn;
        public final String defaultRu;

        public TranslationEntry(String key, String defaultEn, String defaultRu) {
            this.key = key;
            this.defaultEn = defaultEn;
            this.defaultRu = defaultRu;
        }

        @Override
        public Component getNarration() {
            return Component.literal(this.key);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean isHovered, float partialTick) {
            Font font = RuOutEditorScreen.this.font;
            int x = this.getContentX() + 4;
            int y = this.getContentY() + 2;
            int width = this.getContentWidth() - 8;

            boolean isSelected = (RuOutEditorScreen.this.selectedEntry != null && RuOutEditorScreen.this.selectedEntry.key.equals(this.key));
            boolean isCustom = CustomTranslationManager.CUSTOM_TRANSLATIONS.containsKey(this.key);
            String currentRu = CustomTranslationManager.getEffectiveTranslation(this.key);

            // Highlight background if selected or hovered
            if (isSelected) {
                graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), 0x33FFFFFF);
            } else if (isHovered) {
                graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), 0x1AFFFFFF);
            }

            // Row 1: Key identifier (Full ARGB 0xFFFFFFFF)
            Component keyComp;
            if (isCustom) {
                keyComp = Component.literal(this.key).withStyle(ChatFormatting.GOLD).append(Component.literal(" [Изменено]").withStyle(ChatFormatting.GREEN));
            } else if (isSelected) {
                keyComp = Component.literal(this.key).withStyle(ChatFormatting.YELLOW);
            } else {
                keyComp = Component.literal(this.key).withStyle(ChatFormatting.AQUA);
            }
            graphics.text(font, keyComp, x, y, 0xFFFFFFFF);

            // Row 2: EN Preview (Clean newline to arrow)
            int maxChars = Math.max(30, width / 7);
            String cleanEn = this.defaultEn.replace("\n", " ↵ ");
            String enPreview = "EN: " + (cleanEn.length() > maxChars ? cleanEn.substring(0, maxChars - 3) + "..." : cleanEn);
            graphics.text(font, Component.literal(enPreview).withStyle(ChatFormatting.GRAY), x, y + 11, 0xFFAAAAAA);

            // Row 3: RU Preview (Clean newline to arrow)
            String cleanRu = currentRu.replace("\n", " ↵ ");
            String ruPreview = "RU: " + (cleanRu.length() > maxChars ? cleanRu.substring(0, maxChars - 3) + "..." : cleanRu);
            graphics.text(font, Component.literal(ruPreview).withStyle(isCustom ? ChatFormatting.GREEN : ChatFormatting.WHITE), x, y + 21, isCustom ? 0xFF55FF55 : 0xFFFFFFFF);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean isHovered) {
            RuOutEditorScreen.this.selectEntry(this);
            return true;
        }
    }
}
