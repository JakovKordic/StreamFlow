"use client";

import { useState } from "react";
import Topbar from "@/components/layout/topbar";
import Sidebar from "@/components/layout/sidebar";

type AppLayoutProps = {
    children: React.ReactNode;
};

export default function AppLayout({ children }: AppLayoutProps) {
    const [isSidebarOpen, setIsSidebarOpen] = useState(true);

    const toggleSidebar = () => {
        setIsSidebarOpen((previousState) => !previousState);
    };

    return (
        <div className="flex min-h-screen flex-col bg-background text-foreground">
            <Topbar
                onMenuClick={toggleSidebar}
            />

            <div className="flex min-h-0 flex-1">
                <Sidebar isOpen={isSidebarOpen} />

                <div
                    className={`gradient-separator-vertical transition-opacity duration-300 ease-in-out ${
                        isSidebarOpen ? "opacity-100" : "opacity-0"
                    }`}
                />

                <main className="min-w-0 flex-1">
                    {children}
                </main>
            </div>
        </div>
    );
}