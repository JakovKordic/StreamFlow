import type { Metadata } from "next";
import { ThemeProvider } from "@/components/theme/theme-provider";
import AppLayout from "@/components/layout/app-layout";
import "./globals.css";

export const metadata: Metadata = {
  title: "StreamFlow",
  description: "Your multimedia processing and streaming platform.",
};

export default function RootLayout({
                                     children,
                                   }: Readonly<{
  children: React.ReactNode;
}>) {
  return (
      <html lang="en" suppressHydrationWarning>
      <body>
      <ThemeProvider>
        <AppLayout>{children}</AppLayout>
      </ThemeProvider>
      </body>
      </html>
  );
}