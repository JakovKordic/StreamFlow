"use client";

import { useTheme } from "next-themes";

export default function ThemeToggle() {
    const { theme, setTheme } = useTheme();

    return (
        <button
            className="rounded-lg border border-zinc-700 px-4 py-2 text-sm text-foreground hover:bg-zinc-800"
            onClick={() => setTheme(theme === "dark" ? "light" : "dark")}
        >
            {theme === "dark" ? "Switch to light mode" : "Switch to dark mode"}
        </button>
    );
}