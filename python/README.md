# Explore India — Mitra AI Voice Guide (Python)

Standalone Python version of **Explore India** featuring **Mitra**, the AI voice guide for Youth Advancement, Tourism, Sports, Culture, and INR budgeting.

## Features
- **Mitra AI Voice Guide**: Multi-turn chat in 13 languages (English (IN), Hindi, Telugu, Tamil, Kannada, Malayalam, Bengali, Marathi, Gujarati, Punjabi, Odia, Urdu, and Assamese) with Tour Guide, Sports Scout, Culture Story, and Budget Coach modes.
- **Real-Time Audio**: Spoken guidance via `pyttsx3` and optional microphone input via `SpeechRecognition`.
- **AI Trip Planner**: Generates structured day-by-day tourism, youth sports, and culture itineraries with INR cost estimates and youth concession tips.
- **INR Budget Tracker**: Logs expenses by category and runs Mitra's AI Budget Coach.
- **Local Persistence**: Saves trips and expenses to `explore_india_data.json`.

## Setup & Run
```bash
cd python
pip install -r requirements.txt
export GEMINI_API_KEY="your_api_key_here"
python explore_india_mitra.py
```

*(Note: `PyAudio` is optional if you prefer typing instead of microphone input.)*
