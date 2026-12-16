package com.queryquest.progress;

import com.queryquest.hints.WalletView;

/**
 * What the top bar shows on the right: hint bulbs for the current level context and the XP total.
 *
 * @param wallet null when there is no level context yet (then no bulbs are shown)
 */
public record TopBar(WalletView wallet, int xp) {
}
