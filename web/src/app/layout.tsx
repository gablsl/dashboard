import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: { default: "Athena", template: "%s - Athena" },
  description: "Personal dashboard",
  robots: { index: false, follow: false },
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
