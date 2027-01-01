import Topbar from "@/components/layout/topbar";

type AppLayoutProps = {
    children: React.ReactNode;
};

export default function AppLayout({ children }: AppLayoutProps) {
    return (
        <div className="flex min-h-screen flex-col bg-background text-foreground">
            <Topbar />

            <main className="flex flex-1 flex-col">
                {children}
            </main>
        </div>
    );
}