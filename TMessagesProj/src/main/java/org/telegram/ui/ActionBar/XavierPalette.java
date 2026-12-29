package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.SparseIntArray;
import org.telegram.messenger.ApplicationLoader;
import static org.telegram.ui.ActionBar.Theme.*;

/** Install the selected studio profile before Telegram creates cached paints. */
public final class XavierPalette {
    private XavierPalette() {}
    private static final int[] BASE = {0xff071322, 0xff0d1830, 0xff05172b, 0xff0c121b};
    private static final int[] PANEL = {0xff101f34, 0xff1b2c49, 0xff102942, 0xff172230};
    private static final int[] CARD = {0xff192c46, 0xff253d62, 0xc8284463, 0xff1d2b3b};
    private static final int[] ACCENT = {0xffc0a6ff, 0xff93c5ff, 0xff77e0d6, 0xff92ddae,
        0xffffbc82, 0xffffa7cd, 0xffc9d4e6};
    public static final int TEXT = 0xfff1f6ff, SECONDARY = 0xff9baec9, OUTGOING = 0xff274b74;
    public static final int LIST_INSET = 12;
    public static int background(int style) { return BASE[style]; }
    public static int panelColor(int style) { return PANEL[style]; }
    public static int cardColor(int style) { return CARD[style]; }
    public static int accentColor(int index) { return ACCENT[index]; }
    public static int tabColor(int accentColor) {
        return androidx.core.graphics.ColorUtils.blendARGB(0xff101f34, accentColor, .22f);
    }
    public static int corner(int style, int choice) {
        int value = new int[]{10, 18, 24, 28}[choice];
        return style == 1 ? value + 4 : style == 3 ? value / 2 : value;
    }
    public static int spacing(int density) { return density == 0 ? 0 : density == 1 ? 2 : 3; }
    public static volatile boolean active;
    public static int card, accent, radius, gap;
    private static int read(SharedPreferences p, String k, int def, int max) {
        return Math.min(max, Math.max(0, p.getInt(k, def)));
    }

    static void install(SparseIntArray colors, boolean navy) {
        active = navy;
        if (!navy) return;
        SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences(
                "xaviergram_interface_studio", Context.MODE_PRIVATE);
        int style = read(p, "style", 0, 3);
        int base = BASE[style], panel = PANEL[style];
        card = CARD[style];
        accent = ACCENT[read(p, "accent", 1, 6)];
        radius = corner(style, read(p, "corner", 1, 3));
        gap = spacing(read(p, "density", 1, 2));
        put(colors, base,
            key_windowBackgroundGray,
            key_actionBarDefault,
            key_actionBarDefaultArchived,
            key_chat_wallpaper,
            key_glass_targetMainTopPanel);
        put(colors, panel,
            key_windowBackgroundWhite,
            key_dialogBackground,
            key_chat_messagePanelBackground,
            key_actionBarDefaultSubmenuBackground,
            key_chat_inBubble,
            key_glass_targetMainTabs);
        put(colors, card,
            key_dialogBackgroundGray,
            key_chat_inBubbleSelected,
            key_actionBarDefaultSubmenuSeparator,
            key_switchTrack);
        put(colors, TEXT,
            key_windowBackgroundWhiteBlackText,
            key_actionBarDefaultIcon,
            key_actionBarDefaultTitle,
            key_actionBarDefaultSearch,
            key_actionBarDefaultArchivedTitle,
            key_actionBarDefaultArchivedIcon,
            key_actionBarDefaultSubmenuItem,
            key_dialogTextBlack,
            key_chats_name,
            key_chat_messagePanelText,
            key_chat_messageTextIn,
            key_chat_messageTextOut,
            key_glass_defaultText);
        put(colors, SECONDARY,
            key_windowBackgroundWhiteGrayText,
            key_windowBackgroundWhiteGrayText2,
            key_windowBackgroundWhiteGrayText3,
            key_windowBackgroundWhiteGrayText4,
            key_windowBackgroundWhiteGrayIcon,
            key_dialogTextGray,
            key_dialogTextGray2,
            key_chats_message,
            key_chats_message_threeLines,
            key_chats_date,
            key_chats_pinnedIcon,
            key_actionBarDefaultSubtitle,
            key_chat_messagePanelHint,
            key_chat_messagePanelIcons,
            key_actionBarDefaultSubmenuItemIcon,
            key_actionBarDefaultSearchPlaceholder,
            key_glass_tabUnselected,
            key_glass_defaultIcon);
        put(colors, accent,
            key_windowBackgroundWhiteBlueText,
            key_windowBackgroundWhiteBlueText2,
            key_windowBackgroundWhiteBlueText3,
            key_windowBackgroundWhiteBlueText4,
            key_windowBackgroundWhiteBlueText5,
            key_windowBackgroundWhiteBlueText6,
            key_windowBackgroundWhiteBlueText7,
            key_windowBackgroundWhiteBlueHeader,
            key_windowBackgroundWhiteBlueIcon,
            key_windowBackgroundWhiteBlueButton,
            key_dialogTextBlue,
            key_dialogTextBlue2,
            key_dialogTextBlue4,
            key_dialogTextLink,
            key_dialogButton,
            key_chats_actionBackground,
            key_chats_unreadCounter,
            key_chats_actionMessage,
            key_chats_nameMessage,
            key_chats_nameMessage_threeLines,
            key_chat_messagePanelSend,
            key_chat_messagePanelCursor,
            key_chat_inReplyNameText,
            key_chat_outReplyNameText,
            key_chat_inViaBotNameText,
            key_glass_tabSelected,
            key_glass_tabSelectedText,
            key_switchTrackChecked,
            key_featuredStickers_addButton,
            key_featuredStickers_addButton2);
        put(colors, 0xff061426,
            key_chats_actionIcon,
            key_chats_unreadCounterText,
            key_featuredStickers_buttonText);
        put(colors, 0xff9baec9,
            key_chats_unreadCounterMuted);
        put(colors, OUTGOING,
            key_chat_outBubble);
        put(colors, 0xff315e8d,
            key_chat_outBubbleSelected);
        put(colors, 0x2279aeff,
            key_listSelector,
            key_actionBarDefaultSelector);
        put(colors, 0x245989c6,
            key_divider);
        put(colors, 0x00000000,
            key_chats_pinnedOverlay);
        int[][] targets = {
            {key_chat_outBubble}, {key_chat_inBubble}, {key_chat_messageTextOut}, {key_chat_messageTextIn},
            {key_chat_messageLinkIn, key_chat_messageLinkOut}, {key_chat_messagePanelSend, key_chat_messagePanelVoiceBackground},
            {key_chats_unreadCounter}, {key_chats_name}, {key_chats_message, key_chats_message_threeLines},
            {key_chat_wallpaper}, {key_windowBackgroundGray, key_windowBackgroundWhite, key_actionBarDefault}
        };
        for (int i = 0; i < targets.length; i++) {
            int override = p.getInt("palette_" + i, 0);
            if (override != 0) put(colors, override, targets[i]);
        }
        if (p.getInt("palette_6", 0) != 0) {
            colors.put(key_chats_unreadCounterText, androidx.core.graphics.ColorUtils.calculateLuminance(
                colors.get(key_chats_unreadCounter)) > .4 ? 0xff071322 : 0xffffffff);
        }
        colors.delete(key_chat_outBubbleGradient1);
        colors.delete(key_chat_outBubbleGradient2);
        colors.delete(key_chat_outBubbleGradient3);
        colors.delete(key_chat_wallpaper_gradient_to1);
        colors.delete(key_chat_wallpaper_gradient_to2);
        colors.delete(key_chat_wallpaper_gradient_to3);
    }

    private static void put(SparseIntArray colors, int color, int... keys) {
        for (int key : keys) colors.put(key, color);
    }
}
