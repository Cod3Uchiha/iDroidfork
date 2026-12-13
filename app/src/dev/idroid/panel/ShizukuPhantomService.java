// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.os.RemoteException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/** Runs the explicitly requested phantom-process setup with Shizuku's shell identity. */
public final class ShizukuPhantomService extends IShizukuPhantomService.Stub {
    @Override
    public void destroy() {
        System.exit(0);
    }

    @Override
    public String liftPhantomLimit() throws RemoteException {
        try {
            CommandResult result = run("device_config set_sync_disabled_for_tests persistent");
            if (result.exitCode != 0) return failure("Could not prepare device_config", result);

            result = run("device_config put activity_manager max_phantom_processes 2147483647");
            if (result.exitCode != 0) return failure("Could not raise max_phantom_processes", result);

            result = run("settings put global settings_enable_monitor_phantom_procs false");
            if (result.exitCode != 0) return failure("Could not disable the phantom-process monitor", result);

            CommandResult max = run("device_config get activity_manager max_phantom_processes");
            CommandResult monitor = run("settings get global settings_enable_monitor_phantom_procs");
            if (max.exitCode != 0) return failure("Could not verify max_phantom_processes", max);
            if (monitor.exitCode != 0) return failure("Could not verify the phantom-process monitor", monitor);
            if (!"2147483647".equals(max.output.trim()) || !"false".equalsIgnoreCase(monitor.output.trim())) {
                return "VERIFY\nThe commands ran, but Android reported max_phantom_processes="
                        + max.output.trim() + " and settings_enable_monitor_phantom_procs="
                        + monitor.output.trim() + ".";
            }
            return "OK\nAndroid reports max_phantom_processes=2147483647 and the phantom-process monitor is false.";
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return "ERROR\n" + e.getClass().getSimpleName() + ": " + String.valueOf(e.getMessage());
        }
    }

    private static String failure(String label, CommandResult result) {
        String detail = result.output.isEmpty() ? "(no command output)" : result.output;
        return "ERROR\n" + label + " (exit " + result.exitCode + "): " + detail;
    }

    private static CommandResult run(String command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder("/system/bin/sh", "-c", command)
                .redirectErrorStream(true).start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            for (String line; (line = reader.readLine()) != null; ) {
                if (output.length() < 4096) {
                    if (output.length() > 0) output.append('\n');
                    output.append(line);
                }
            }
        }
        return new CommandResult(process.waitFor(), output.toString());
    }

    private static final class CommandResult {
        final int exitCode;
        final String output;

        CommandResult(int exitCode, String output) {
            this.exitCode = exitCode;
            this.output = output;
        }
    }
}
