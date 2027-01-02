import { Menu, Settings } from "lucide-react";
import ThemeToggle from "@/components/theme/theme-toggle";

type TopbarProps = {
    onMenuClick: () => void;
};

export default function Topbar({ onMenuClick }: TopbarProps) {
    return (
        <>
            <header className="flex h-14 items-center justify-between pl-1 pr-2 bg-topbar">
                <div className="flex items-center gap-2">
                    <button
                        onClick={onMenuClick}
                        className="flex size-9 shrink-0 items-center justify-center rounded-md p-0 text-muted-foreground transition-colors hover:bg-surface hover:text-foreground"
                        aria-label="Toggle sidebar"
                    >
                        <Menu size={20} strokeWidth={1.8} />
                    </button>

                    <h1 className="text-lg font-semibold tracking-tight">
                        StreamFlow
                    </h1>
                </div>

                <div className="flex items-center gap-2">
                    <ThemeToggle />

                    <button
                        className="flex size-9 shrink-0 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-surface hover:text-foreground"
                        aria-label="Settings"
                    >
                        <Settings size={20} strokeWidth={1.8} />
                    </button>
                </div>
            </header>

            <div className="gradient-separator" />
        </>
    );
}