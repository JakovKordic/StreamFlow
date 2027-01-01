import ThemeToggle from "@/components/theme/theme-toggle";

type AppLayoutProps = {
    children: React.ReactNode;
};

export default function AppLayout({ children }: AppLayoutProps) {
    return (
        <div className="flex min-h-screen bg-background text-foreground">
            <main className="flex flex-1 flex-col">
                {children}
            </main>
        </div>
    );
}