import type { Metadata } from "next";
import { requirePage } from "@/server/api";
import styles from "../page.module.css";
import { Login } from "./login";

export const metadata: Metadata = { title: "Log in" };

export default async function LoginPage() {
  await requirePage("/login");

  return (
    <main className={styles.page}>
      <h1 className={styles.title}>Log in to Athena</h1>
      <Login />
    </main>
  );
}
