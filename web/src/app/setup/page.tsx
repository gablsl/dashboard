import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { readSetupOpen } from "@/server/api";
import styles from "../page.module.css";
import { SignUp } from "./sign-up";

export const metadata: Metadata = { title: "Create your account" };

export default async function SetupPage() {
  if ((await readSetupOpen()) === false) redirect("/");

  return (
    <main className={styles.page}>
      <div className={styles.intro}>
        <h1 className={styles.title}>Create your account</h1>
        <p>Athena is for one person. After you create this account, nobody else can sign up.</p>
      </div>
      <SignUp />
    </main>
  );
}
