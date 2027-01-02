import { LayoutDashboard, Video, Music } from "lucide-react";

type SidebarProps = {
    isOpen: boolean;
};

const navigationItems = [
    {
        label: "Dashboard",
        icon: LayoutDashboard,
    },
    {
        label: "Videos",
        icon: Video,
    },
    {
        label: "Audio",
        icon: Music,
    },
];

export default function Sidebar({ isOpen }: SidebarProps) {
    return (
        <aside
            className={`flex shrink-0 flex-col overflow-hidden bg-background transition-[width] duration-300 ease-in-out ${
                isOpen ? "w-56" : "w-0"
            }`}
        >
            <nav
                className={`flex flex-col gap-1 px-3 py-6 transition-all duration-150 ease-in-out ${
                    isOpen
                        ? "translate-x-0 opacity-100"
                        : "-translate-x-8 opacity-0"
                }`}
            >
                {navigationItems.map((item) => {
                    const Icon = item.icon;

                    return (
                        <button
                            key={item.label}
                            className="flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-sm text-muted-foreground transition-colors hover:bg-surface hover:text-foreground"
                        >
                            <Icon size={18} strokeWidth={1.8} />
                            <span className="whitespace-nowrap">{item.label}</span>
                        </button>
                    );
                })}
            </nav>
        </aside>
    );
}