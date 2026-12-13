// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

interface IShizukuPhantomService {
    // Reserved Shizuku UserService teardown transaction (16777114 in AIDL).
    void destroy() = 16777114;

    // Applies and verifies the Android phantom-process settings as shell/root.
    String liftPhantomLimit() = 1;
}
