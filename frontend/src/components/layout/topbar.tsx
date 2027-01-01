import ThemeToggle from "@/components/theme/theme-toggle";

export default function Topbar() {
    return (
        <>
            <header className="flex h-14 items-center justify-between px-6">
                <div className="flex items-center gap-3">
                    <h1 className="text-lg font-semibold tracking-tight">
                        StreamFlow
                    </h1>
                </div>

                <div className="flex items-center gap-4">
                    <ThemeToggle />
                </div>
            </header>

            <div className="gradient-separator" />
        </>
    );
}