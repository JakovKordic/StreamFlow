"use client";

import { useTheme } from "next-themes";
import { useEffect, useState } from "react";

export default function ThemeToggle() {
    const [mounted, setMounted] = useState(false);

    useEffect(() => {
        setMounted(true);
    }, []);

    const { theme, setTheme } = useTheme();

    if (!mounted) {
        return null;
    }

    return (
        <button
            className="rounded-lg border border-zinc-700 px-4 py-2 text-sm text-foreground hover:bg-zinc-800"
            onClick={() => setTheme(theme === "dark" ? "light" : "dark")}
        >
            {theme === "dark" ? "Switch to light mode" : "Switch to dark mode"}
        </button>
    );
}