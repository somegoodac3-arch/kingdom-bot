import json
import os
import tkinter as tk
from tkinter import filedialog, messagebox

APP_NAME = "RallyMax Desktop Companion"
DEFAULT = {
    "profile_name": "My Lords Mobile profile",
    "game": "Lords Mobile",
    "action_delay_ms": 1000,
    "notes": "",
    "action_plan": "Review kingdom screen\nCheck construction queue\nCheck research queue\nReview troop training\nCheck guild activity"
}

class RallyMaxDesktop:
    def __init__(self, root):
        self.root = root
        self.root.title(APP_NAME)
        self.root.geometry("780x650")
        self.root.minsize(650, 520)
        self.root.configure(bg="#071326")
        self.data = DEFAULT.copy()
        self.path = os.path.join(os.path.expanduser("~"), "RallyMax")
        os.makedirs(self.path, exist_ok=True)
        self.profile_file = os.path.join(self.path, "profile.json")
        self._build()
        self.load_local()

    def label(self, parent, text, size=11, color="#d8e8ff", bold=False):
        return tk.Label(parent, text=text, bg=parent["bg"], fg=color,
                        font=("Segoe UI", size, "bold" if bold else "normal"))

    def _build(self):
        header = tk.Frame(self.root, bg="#0b2850", padx=20, pady=18)
        header.pack(fill="x", padx=16, pady=(16, 10))
        self.label(header, "RALLYMAX DESKTOP", 22, "#ffffff", True).pack(anchor="w")
        self.label(header, "PROFILE • BACKUP • UPDATE COMPANION", 10, "#69c8ff", True).pack(anchor="w", pady=(4,0))
        self.label(self.root, "Profile name", 11, "#ffffff", True).pack(anchor="w", padx=20, pady=(8,3))
        self.name = tk.Entry(self.root, font=("Segoe UI", 11), bg="#102744", fg="white", insertbackground="white", relief="flat")
        self.name.pack(fill="x", padx=20, ipady=8)
        self.label(self.root, "Game", 11, "#ffffff", True).pack(anchor="w", padx=20, pady=(12,3))
        self.game = tk.StringVar(value="Lords Mobile")
        tk.OptionMenu(self.root, self.game, "Lords Mobile", "Township").pack(anchor="w", padx=20)
        self.label(self.root, "Action delay (milliseconds)", 11, "#ffffff", True).pack(anchor="w", padx=20, pady=(12,3))
        self.delay = tk.Entry(self.root, font=("Segoe UI", 11), bg="#102744", fg="white", insertbackground="white", relief="flat")
        self.delay.pack(anchor="w", padx=20, ipadx=30, ipady=7)
        self.label(self.root, "Action plan / notes (one item per line)", 11, "#ffffff", True).pack(anchor="w", padx=20, pady=(12,3))
        self.plan = tk.Text(self.root, height=12, font=("Consolas", 10), bg="#0c2039", fg="#e7f2ff", insertbackground="white", relief="flat")
        self.plan.pack(fill="both", expand=True, padx=20, pady=(0,10))
        row = tk.Frame(self.root, bg="#071326")
        row.pack(fill="x", padx=16, pady=8)
        for title, command in [("SAVE PROFILE", self.save_local), ("BACKUP JSON", self.backup),
                               ("RESTORE JSON", self.restore), ("EXPORT PLAN TXT", self.export_plan)]:
            tk.Button(row, text=title, command=command, bg="#1264a3", fg="white",
                      activebackground="#258bd2", activeforeground="white",
                      relief="flat", padx=12, pady=10, font=("Segoe UI", 9, "bold")).pack(side="left", padx=4)
        self.status = self.label(self.root, "Ready • Backups are stored wherever you choose.", 9, "#8db8dd")
        self.status.pack(anchor="w", padx=20, pady=(0,12))
        self.label(self.root, "Desktop companion does not control the game or bypass Android permissions. Import/export files can be moved to your tablet manually.", 9, "#9bb0c8").pack(anchor="w", padx=20, pady=(0,12))

    def collect(self):
        try:
            delay = max(100, min(10000, int(self.delay.get().strip())))
        except ValueError:
            raise ValueError("Action delay must be a number between 100 and 10000.")
        return {"profile_name": self.name.get().strip() or "RallyMax profile",
                "game": self.game.get(), "action_delay_ms": delay,
                "notes": "", "action_plan": self.plan.get("1.0", "end").strip()}

    def apply(self, data):
        self.name.delete(0, "end"); self.name.insert(0, data.get("profile_name", "RallyMax profile"))
        self.game.set(data.get("game", "Lords Mobile"))
        self.delay.delete(0, "end"); self.delay.insert(0, str(data.get("action_delay_ms", 1000)))
        self.plan.delete("1.0", "end"); self.plan.insert("1.0", data.get("action_plan", ""))

    def save_local(self):
        try:
            data = self.collect()
            with open(self.profile_file, "w", encoding="utf-8") as f: json.dump(data, f, indent=2)
            self.apply(data); self.status.config(text="Saved locally: " + self.profile_file)
        except Exception as e: messagebox.showerror("Save failed", str(e))

    def load_local(self):
        if os.path.exists(self.profile_file):
            try:
                with open(self.profile_file, encoding="utf-8") as f: self.apply(json.load(f))
                self.status.config(text="Loaded local profile.")
            except Exception: pass
        else:
            self.apply(DEFAULT)

    def backup(self):
        try:
            data = self.collect()
            path = filedialog.asksaveasfilename(defaultextension=".json", initialfile="RallyMax-profile-backup.json",
                                                filetypes=[("JSON backup", "*.json")])
            if not path: return
            with open(path, "w", encoding="utf-8") as f: json.dump(data, f, indent=2)
            self.status.config(text="Backup created: " + path)
        except Exception as e: messagebox.showerror("Backup failed", str(e))

    def restore(self):
        path = filedialog.askopenfilename(filetypes=[("JSON backup", "*.json")])
        if not path: return
        try:
            with open(path, encoding="utf-8") as f: data = json.load(f)
            self.apply(data); self.status.config(text="Backup loaded. Press SAVE PROFILE to keep it.")
        except Exception as e: messagebox.showerror("Restore failed", str(e))

    def export_plan(self):
        path = filedialog.asksaveasfilename(defaultextension=".txt", initialfile="RallyMax-action-plan.txt",
                                            filetypes=[("Text file", "*.txt")])
        if not path: return
        with open(path, "w", encoding="utf-8") as f: f.write(self.plan.get("1.0", "end").strip() + "\n")
        self.status.config(text="Action plan exported: " + path)

if __name__ == "__main__":
    root = tk.Tk()
    RallyMaxDesktop(root)
    root.mainloop()
