"""
Explore India — Mitra AI Voice Guide (Python CLI Edition)
Youth Advancement, Tourism, Sports, Culture & Smart INR Budget Planner.

Setup:
  pip install -r requirements.txt
  export GEMINI_API_KEY="your_api_key_here"
  python explore_india_mitra.py
"""

from __future__ import annotations

import json
import os
from dataclasses import asdict, dataclass, field
from pathlib import Path
from typing import List, Optional

try:
    from google import genai
    from google.genai import types
except ImportError:
    genai = None  # type: ignore[assignment]
    types = None  # type: ignore[assignment]

try:
    import pyttsx3
except ImportError:
    pyttsx3 = None  # type: ignore[assignment]

try:
    import speech_recognition as sr
except ImportError:
    sr = None  # type: ignore[assignment]


DATA_FILE = Path("explore_india_data.json")
MODEL_NAME = os.environ.get("GEMINI_MODEL", "gemini-4-hydrogen")

MITRA_SYSTEM_INSTRUCTION = (
    "You are Mitra, an energetic, warm, and deeply knowledgeable AI voice guide "
    "dedicated to Youth Advancement, Tourism, Sports, and Culture across India. "
    "Speak in crisp, natural sentences designed for real-time audio narration — "
    "avoid markdown bullet symbols, asterisks, emojis, or hashtags. "
    "Always keep practical youth budgets in Indian Rupees (INR), highlight "
    "traditional and modern Indian sports hubs (trekking, rafting, cycling, "
    "kabaddi, kho-kho, Khelo India venues, youth camps), and share authentic "
    "cultural stories and heritage context."
)

CATEGORIES = ["STAY", "TRANSPORT", "FOOD", "SPORTS", "CULTURE", "OTHER"]
LANGUAGES = {
    "English (IN)": "en-IN",
    "Hindi": "hi-IN",
    "Telugu": "te-IN",
    "Tamil": "ta-IN",
    "Kannada": "kn-IN",
    "Malayalam": "ml-IN",
    "Bengali": "bn-IN",
    "Marathi": "mr-IN",
    "Gujarati": "gu-IN",
    "Punjabi": "pa-IN",
    "Odia": "or-IN",
    "Urdu": "ur-IN",
    "Assamese": "as-IN",
}
LANGUAGE_NAMES = list(LANGUAGES.keys())


@dataclass
class ItineraryStop:
    day: int
    title: str
    category: str
    location: str
    estimated_cost_inr: int
    duration: str
    guidance_script: str
    completed: bool = False


@dataclass
class TripPlan:
    title: str
    region: str
    duration_days: int
    budget_limit_inr: int
    estimated_cost_inr: int
    focus: str
    summary: str
    youth_note: str
    itinerary: List[ItineraryStop] = field(default_factory=list)


@dataclass
class BudgetExpense:
    title: str
    category: str
    amount_inr: int
    trip_title: str = "General"
    note: str = ""


class LocalStore:
    def __init__(self, path: Path = DATA_FILE) -> None:
        self.path = path
        self.trips: List[dict] = []
        self.expenses: List[dict] = []
        self.load()

    def load(self) -> None:
        if not self.path.exists():
            return
        try:
            data = json.loads(self.path.read_text(encoding="utf-8"))
            self.trips = data.get("trips", [])
            self.expenses = data.get("expenses", [])
        except (OSError, json.JSONDecodeError):
            self.trips = []
            self.expenses = []

    def save(self) -> None:
        payload = {"trips": self.trips, "expenses": self.expenses}
        self.path.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")

    def add_trip(self, trip: TripPlan) -> None:
        self.trips.append(asdict(trip))
        self.save()

    def add_expense(self, expense: BudgetExpense) -> None:
        self.expenses.append(asdict(expense))
        self.save()


class AudioGuide:
    def __init__(self) -> None:
        self.auto_speak = True
        self._engine = None
        if pyttsx3 is not None:
            try:
                self._engine = pyttsx3.init()
                self._engine.setProperty("rate", 172)
            except Exception:
                self._engine = None

    def speak(self, text: str) -> None:
        if not self.auto_speak or not text.strip():
            return
        if self._engine is None:
            return
        try:
            clean = text.replace("*", " ").replace("#", " ").strip()
            self._engine.say(clean)
            self._engine.runAndWait()
        except Exception as exc:
            print(f"[Audio notice] Could not speak audio: {exc}")

    def listen_once(self, language_label: str = "English (IN)") -> Optional[str]:
        if sr is None:
            print("SpeechRecognition is not installed. Type your question instead.")
            return None
        lang_tag = LANGUAGES.get(language_label, "en-IN")
        recognizer = sr.Recognizer()
        try:
            with sr.Microphone() as source:
                print(f"Listening ({language_label})... speak now.")
                recognizer.adjust_for_ambient_noise(source, duration=0.4)
                audio = recognizer.listen(source, timeout=6, phrase_time_limit=12)
            text = recognizer.recognize_google(audio, language=lang_tag)
            print(f"You said: {text}")
            return text
        except Exception as exc:
            print(f"[Mic notice] {exc}")
            return None


class MitraClient:
    def __init__(self) -> None:
        api_key = os.environ.get("GEMINI_API_KEY", "").strip()
        if genai is None:
            raise RuntimeError("Install dependencies first: pip install -r requirements.txt")
        if not api_key:
            raise RuntimeError(
                "Missing GEMINI_API_KEY environment variable. "
                "Set it with: export GEMINI_API_KEY='your_key'"
            )
        self.client = genai.Client(api_key=api_key)
        self.history: List[dict] = []

    def ask_mitra(self, question: str, mode: str, language: str) -> str:
        prompt = f"Mode: {mode}. Respond in {language}. Question: {question}"
        contents = self.history + [{"role": "user", "parts": [{"text": prompt}]}]
        response = self.client.models.generate_content(
            model=MODEL_NAME,
            contents=contents,
            config=types.GenerateContentConfig(
                system_instruction=MITRA_SYSTEM_INSTRUCTION,
            ),
        )
        reply = (response.text or "").strip()
        if reply:
            self.history.append({"role": "user", "parts": [{"text": question}]})
            self.history.append({"role": "model", "parts": [{"text": reply}]})
            self.history = self.history[-16:]
        return reply

    def generate_trip_plan(
        self,
        region: str,
        days: int,
        budget_inr: int,
        focus: str,
        style: str,
        language: str,
    ) -> TripPlan:
        schema = {
            "type": "OBJECT",
            "properties": {
                "title": {"type": "STRING"},
                "region": {"type": "STRING"},
                "estimatedCostInr": {"type": "INTEGER"},
                "summary": {"type": "STRING"},
                "youthNote": {"type": "STRING"},
                "itinerary": {
                    "type": "ARRAY",
                    "items": {
                        "type": "OBJECT",
                        "properties": {
                            "day": {"type": "INTEGER"},
                            "title": {"type": "STRING"},
                            "category": {"type": "STRING", "enum": ["TOURISM", "SPORTS", "CULTURE"]},
                            "location": {"type": "STRING"},
                            "estimatedCostInr": {"type": "INTEGER"},
                            "duration": {"type": "STRING"},
                            "guidanceScript": {"type": "STRING"},
                        },
                        "required": [
                            "day",
                            "title",
                            "category",
                            "location",
                            "estimatedCostInr",
                            "duration",
                            "guidanceScript",
                        ],
                    },
                },
            },
            "required": ["title", "region", "estimatedCostInr", "summary", "youthNote", "itinerary"],
        }

        stop_count = max(4, min(14, days * 2))
        prompt = (
            f"Create an authentic India exploration itinerary for youth travelers.\n"
            f"Destination/Region: {region}\n"
            f"Duration: {days} days\n"
            f"Budget cap: INR {budget_inr}\n"
            f"Primary focus: {focus}\n"
            f"Travel style: {style}\n"
            f"Audio script language: {language}\n"
            f"Generate about {stop_count} stops mixing TOURISM, SPORTS (trekking, rafting, cycling, "
            f"Khelo India hubs, kabaddi/kho-kho), and CULTURE (heritage monuments, crafts, folk music).\n"
            f"Include realistic INR costs and youth hostel / student rail pass savings tips."
        )

        response = self.client.models.generate_content(
            model=MODEL_NAME,
            contents=prompt,
            config=types.GenerateContentConfig(
                response_mime_type="application/json",
                response_schema=schema,
                max_output_tokens=8192,
            ),
        )
        data = json.loads(response.text)
        stops = [
            ItineraryStop(
                day=int(item.get("day", 1)),
                title=item.get("title", "Stop"),
                category=item.get("category", "TOURISM"),
                location=item.get("location", region),
                estimated_cost_inr=int(item.get("estimatedCostInr", 0)),
                duration=item.get("duration", "2 hrs"),
                guidance_script=item.get("guidanceScript", ""),
            )
            for item in data.get("itinerary", [])
        ]
        return TripPlan(
            title=data.get("title", f"{region} Youth Trail"),
            region=data.get("region", region),
            duration_days=days,
            budget_limit_inr=budget_inr,
            estimated_cost_inr=int(data.get("estimatedCostInr", sum(s.estimated_cost_inr for s in stops))),
            focus=focus,
            summary=data.get("summary", ""),
            youth_note=data.get("youthNote", ""),
            itinerary=stops,
        )

    def analyze_budget(self, total_budget: int, expenses: List[dict], language: str) -> str:
        total_spent = sum(int(e["amount_inr"]) for e in expenses)
        by_cat: dict[str, int] = {}
        for exp in expenses:
            cat = exp["category"]
            by_cat[cat] = by_cat.get(cat, 0) + int(exp["amount_inr"])
        summary = ", ".join(f"{k}: INR {v}" for k, v in by_cat.items()) or "No expenses logged yet."
        prompt = (
            f"Analyze this young traveler's India budget and give 3 spoken-friendly cost-saving tips.\n"
            f"Language: {language}\n"
            f"Total planned budget: INR {total_budget}\n"
            f"Total spent so far: INR {total_spent}\n"
            f"By category: {summary}\n"
            f"Mention Youth Hostels Association of India (YHAI), student rail planning, shared sports gear, "
            f"and combo monument passes. No markdown symbols."
        )
        response = self.client.models.generate_content(
            model=MODEL_NAME,
            contents=prompt,
            config=types.GenerateContentConfig(
                system_instruction=MITRA_SYSTEM_INSTRUCTION,
            ),
        )
        return (response.text or "").strip()


def format_inr(amount: int) -> str:
    return f"₹{amount:,.0f}"


def voice_guide_menu(mitra: MitraClient, audio: AudioGuide, language: str) -> None:
    modes = {
        "1": "Tour Guide",
        "2": "Sports Scout",
        "3": "Culture Story",
        "4": "Budget Coach",
    }
    print("\nChoose Mitra mode: 1) Tour Guide  2) Sports Scout  3) Culture Story  4) Budget Coach")
    mode = modes.get(input("Mode [1]: ").strip() or "1", "Tour Guide")
    print(f"Mitra ({mode}, {language}). Press 'm' for mic, or type your question ('q' to return).")
    while True:
        user_input = input("\nYou: ").strip()
        if user_input.lower() == "q":
            break
        if user_input.lower() == "m":
            spoken = audio.listen_once(language)
            if not spoken:
                continue
            user_input = spoken
        if not user_input:
            continue
        reply = mitra.ask_mitra(user_input, mode, language)
        print(f"\nMitra: {reply}")
        audio.speak(reply)


def planner_menu(mitra: MitraClient, store: LocalStore, audio: AudioGuide, language: str) -> None:
    region = input("\nDestination/region in India (e.g. Rishikesh, Jaipur, Hampi): ").strip()
    if not region:
        return
    try:
        days = max(1, min(30, int(input("Duration in days [4]: ").strip() or "4")))
        budget = max(1000, int(input("Target budget in INR [15000]: ").strip() or "15000"))
    except ValueError:
        print("Invalid number entered.")
        return
    focus = (input("Focus (BALANCED / TOURISM / SPORTS / CULTURE) [BALANCED]: ").strip() or "BALANCED").upper()
    style = input("Travel style (Backpacker / Student Group / Balanced) [Student Group]: ").strip() or "Student Group"

    print("\nMitra is crafting your itinerary...")
    trip = mitra.generate_trip_plan(region, days, budget, focus, style, language)
    store.add_trip(trip)

    print(f"\n=== {trip.title} ({trip.region}) ===")
    print(f"Duration: {trip.duration_days} days | Est: {format_inr(trip.estimated_cost_inr)} / Budget: {format_inr(trip.budget_limit_inr)}")
    print(f"Summary: {trip.summary}")
    print(f"Youth Tip: {trip.youth_note}\n")
    for stop in trip.itinerary:
        print(f"Day {stop.day} [{stop.category}] {stop.title} — {stop.location} ({format_inr(stop.estimated_cost_inr)}, {stop.duration})")
        print(f"   Audio script: {stop.guidance_script}")

    audio.speak(f"Your plan {trip.title} for {trip.duration_days} days is saved. {trip.summary}")


def view_trips(store: LocalStore, audio: AudioGuide) -> None:
    if not store.trips:
        print("\nNo saved trips yet.")
        return
    print("\n--- Saved Trips ---")
    for idx, trip in enumerate(store.trips, start=1):
        print(
            f"{idx}. {trip['title']} ({trip['region']}) — "
            f"{trip['duration_days']} days, Est. {format_inr(trip['estimated_cost_inr'])}"
        )
    pick = input("Enter trip number to play audio overview (Enter to skip): ").strip()
    if pick.isdigit() and 1 <= int(pick) <= len(store.trips):
        t = store.trips[int(pick) - 1]
        print(f"\n{t['summary']}\nYouth Tip: {t['youth_note']}")
        audio.speak(f"{t['title']} in {t['region']}. {t['summary']}")


def budget_menu(mitra: MitraClient, store: LocalStore, audio: AudioGuide, language: str) -> None:
    while True:
        total_budget = sum(int(t.get("budget_limit_inr", 0)) for t in store.trips) or 15000
        total_spent = sum(int(e.get("amount_inr", 0)) for e in store.expenses)
        remaining = max(0, total_budget - total_spent)
        print(f"\n--- INR Budget ({format_inr(total_spent)} spent / {format_inr(total_budget)} target, {format_inr(remaining)} left) ---")
        print("1) Log Expense   2) View Expenses   3) Ask Mitra Budget Coach   4) Back")
        choice = input("Choice: ").strip()
        if choice == "1":
            title = input("Expense title: ").strip()
            if not title:
                continue
            print("Categories:", ", ".join(CATEGORIES))
            category = (input("Category [STAY]: ").strip() or "STAY").upper()
            if category not in CATEGORIES:
                category = "OTHER"
            try:
                amount = int(input("Amount in INR: ").strip())
                if amount <= 0:
                    raise ValueError
            except ValueError:
                print("Enter a valid positive amount.")
                continue
            note = input("Note (optional): ").strip()
            store.add_expense(BudgetExpense(title=title, category=category, amount_inr=amount, note=note))
            print(f"Saved {format_inr(amount)} for {title}.")
        elif choice == "2":
            if not store.expenses:
                print("No expenses logged yet.")
            for e in store.expenses:
                note_part = f" — {e['note']}" if e.get("note") else ""
                print(f"- [{e['category']}] {e['title']}: {format_inr(e['amount_inr'])}{note_part}")
        elif choice == "3":
            advice = mitra.analyze_budget(total_budget, store.expenses, language)
            print(f"\nMitra Budget Coach: {advice}")
            audio.speak(advice)
        elif choice == "4":
            break


def main() -> None:
    print("=========================================")
    print("  Explore India — Mitra AI Voice Guide   ")
    print("  Youth, Tourism, Sports & Culture       ")
    print("=========================================")

    store = LocalStore()
    audio = AudioGuide()
    language = LANGUAGE_NAMES[0]

    try:
        mitra = MitraClient()
    except RuntimeError as exc:
        print(f"\nSetup error: {exc}")
        return

    while True:
        print(f"\n[Language: {language} | Auto-speak: {'ON' if audio.auto_speak else 'OFF'}]")
        print("1) Talk to Mitra (Voice / Text Guide)")
        print("2) Generate AI Trip Plan (Tourism + Sports + Culture)")
        print("3) View Saved Trips & Play Audio Overview")
        print("4) INR Budget Tracker & AI Coach")
        print("5) Switch Language / Toggle Auto-Speak")
        print("6) Exit")
        choice = input("Select option: ").strip()

        if choice == "1":
            voice_guide_menu(mitra, audio, language)
        elif choice == "2":
            planner_menu(mitra, store, audio, language)
        elif choice == "3":
            view_trips(store, audio)
        elif choice == "4":
            budget_menu(mitra, store, audio, language)
        elif choice == "5":
            print("Languages:", ", ".join(f"{i+1}) {lang}" for i, lang in enumerate(LANGUAGE_NAMES)))
            lang_pick = input("Choose language number (Enter to keep): ").strip()
            if lang_pick.isdigit() and 1 <= int(lang_pick) <= len(LANGUAGE_NAMES):
                language = LANGUAGE_NAMES[int(lang_pick) - 1]
            toggle = input("Toggle auto-speak? (y/n): ").strip().lower()
            if toggle == "y":
                audio.auto_speak = not audio.auto_speak
        elif choice == "6":
            print("Namaste! Enjoy exploring India with Mitra.")
            break


if __name__ == "__main__":
    main()
