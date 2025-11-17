# Migration Guide: Google Sheets → Local Storage + LLM

This guide walks you through migrating from Google Sheets to local storage with LLM-powered market selection.

## 🎯 Benefits of Migration

- ✅ **No external dependencies** - Works without Google Sheets API
- ✅ **Faster** - No network calls for market data
- ✅ **Smarter** - LLM analyzes market dynamics
- ✅ **Automated** - Can run fully autonomously
- ✅ **Auditable** - All decisions logged with reasoning
- ✅ **Cost-effective** - ~$50-100/month for LLM usage

## 📋 Prerequisites

1. **OpenRouter Account**: Sign up at https://openrouter.ai/
2. **API Key**: Get your key from https://openrouter.ai/keys
3. **Existing data**: Your Google Sheets should be populated (or use local-only mode)

## 🔧 Step 1: Update Environment Variables

Add these to your `.env` file:

```bash
# Enable local storage mode
USE_LOCAL_STORAGE=true

# OpenRouter API key (required for LLM features)
OPENROUTER_API_KEY=sk-or-v1-xxx...

# Optional: Choose your LLM models
LLM_MODEL_FAST=google/gemini-flash-1.5
LLM_MODEL_STANDARD=anthropic/claude-3-sonnet
LLM_MODEL_ADVANCED=anthropic/claude-3-opus

# Optional: Fallback models
LLM_FALLBACK_MODELS=["openai/gpt-4-turbo"]

# Optional: Metadata
OPENROUTER_SITE_URL=https://github.com/anilcse/Polyagent
OPENROUTER_APP_NAME=PolyMaker
```

## 📦 Step 2: Install New Dependencies

```bash
# Install updated dependencies
uv sync
```

This adds:
- `openai` - For OpenRouter API access
- `rich` - For beautiful terminal output

## 📥 Step 3: Migrate Existing Data (Optional)

If you have existing data in Google Sheets, migrate it:

```bash
# This will export your sheets to local JSON files
uv run python migrate_from_sheets.py
```

This creates:
- `local_data/all_markets.json` - All markets
- `local_data/selected_markets.json` - Selected markets
- `local_data/hyperparameters.json` - Trading parameters
- `local_data/backups/` - Timestamped backups

**Note**: If you don't have Google Sheets data, skip this step and proceed to Step 4.

## 🔄 Step 4: Update Market Data

Fetch the latest markets from Polymarket:

```bash
# This will fetch all markets and save to local storage
uv run python update_markets.py
```

This script now:
- Detects `USE_LOCAL_STORAGE=true` in .env
- Fetches markets from Polymarket API
- Calculates rewards and volatility
- Saves to `local_data/all_markets.json` (instead of Google Sheets)

## 🤖 Step 5: Select Markets with LLM

Use the new LLM-powered market selection:

```bash
# Interactive mode (recommended for first time)
uv run python select_markets.py --max-markets 10

# Auto mode (no confirmation)
uv run python select_markets.py --max-markets 10 --auto

# Use faster model (cheaper)
uv run python select_markets.py --model fast --max-markets 10

# Use advanced model (better analysis)
uv run python select_markets.py --model advanced --max-markets 10 --detailed
```

The script will:
1. Load all available markets
2. Apply hard filters (reward, volatility, spread)
3. Use LLM to analyze and rank markets
4. Get optimal trading parameters for each
5. Save selections to `local_data/selected_markets.json`

## ▶️ Step 6: Run the Trading Bot

Start your bot as usual:

```bash
uv run python main.py
```

The bot will:
- Detect `USE_LOCAL_STORAGE=true`
- Load markets from `local_data/selected_markets.json`
- Trade on selected markets
- No Google Sheets interaction needed!

## 🔄 Step 7: Automate Market Updates (Optional)

### Option A: Manual Updates
Run these periodically (e.g., every 6 hours):
```bash
# Update available markets
uv run python update_markets.py

# Re-select best markets with LLM
uv run python select_markets.py --auto --max-markets 10
```

### Option B: Automated Script
Create a cron job or systemd timer:
```bash
# Edit crontab
crontab -e

# Add this line (runs every 6 hours)
0 */6 * * * cd /path/to/poly-maker && uv run python update_markets.py && uv run python select_markets.py --auto
```

## 📊 Monitoring Your Local Storage

Check storage status anytime:

```python
from poly_data.local_storage import get_storage_status
import json

status = get_storage_status()
print(json.dumps(status, indent=2))
```

Or inspect files directly:
```bash
ls -lh local_data/
cat local_data/selected_markets.json | jq .
```

## 🔙 Rollback to Google Sheets (If Needed)

If you need to go back:

```bash
# Set in .env
USE_LOCAL_STORAGE=false

# Restart bot
uv run python main.py
```

The bot will automatically use Google Sheets again.

## 🎨 Advanced Usage

### Compare Multiple Models
```bash
# See recommendations from different models
uv run python select_markets.py --compare "gemini-flash,claude-sonnet,gpt-4"
```

### Custom Filters
```bash
# More aggressive filtering
uv run python select_markets.py \
  --min-reward 1.5 \
  --max-volatility 15.0 \
  --max-markets 5
```

### Detailed Analysis
```bash
# Get full reasoning for each market
uv run python select_markets.py --detailed
```

## 💰 Cost Management

### Estimated Costs (via OpenRouter)

**Fast Model** (Gemini Flash):
- ~$0.01 per 100 markets analyzed
- Daily: ~$0.30
- Monthly: ~$10

**Standard Model** (Claude Sonnet):
- ~$0.10 per 20 markets analyzed
- Daily: ~$1.50
- Monthly: ~$45

**Advanced Model** (Claude Opus):
- ~$0.30 per 10 markets analyzed  
- Daily: ~$3.00
- Monthly: ~$90

### Recommended Strategy
- Use **fast** model for daily filtering
- Use **standard** model for weekly re-evaluation
- Use **advanced** model for complex edge cases only

## 🐛 Troubleshooting

### "OPENROUTER_API_KEY not found"
- Make sure you added `OPENROUTER_API_KEY=...` to your `.env` file
- Check that your key starts with `sk-or-v1-`

### "No markets found in local storage"
- Run `uv run python update_markets.py` first
- Or run `uv run python migrate_from_sheets.py` to import from sheets

### "Model failed" errors
- Check your OpenRouter account has credits
- Try a fallback model: `--model fast` or `--model standard`
- Check OpenRouter status: https://openrouter.ai/status

### Bot can't find markets
- Ensure `USE_LOCAL_STORAGE=true` in `.env`
- Verify `local_data/selected_markets.json` exists and has data
- Check file permissions

## 📚 File Structure

After migration, you'll have:

```
poly-maker/
├── local_data/
│   ├── all_markets.json          # All available markets
│   ├── selected_markets.json     # LLM-selected markets
│   ├── hyperparameters.json      # Trading parameters
│   ├── market_metadata.json      # Performance tracking
│   └── backups/                  # Timestamped backups
├── poly_data/
│   ├── local_storage.py          # Storage management
│   ├── llm_advisor.py           # LLM integration
│   └── utils.py                 # Updated for dual mode
├── select_markets.py            # LLM market selector
├── migrate_from_sheets.py       # One-time migration
└── update_markets.py            # Updated for local storage
```

## ✅ Verification Checklist

- [ ] `USE_LOCAL_STORAGE=true` in `.env`
- [ ] `OPENROUTER_API_KEY` set in `.env`
- [ ] Dependencies installed (`uv sync`)
- [ ] Local data exists (`local_data/*.json`)
- [ ] Markets selected (`select_markets.py` ran successfully)
- [ ] Bot starts without errors (`main.py`)
- [ ] Trading works normally

## 🎉 Next Steps

Once migrated:

1. **Monitor LLM selections** - Review which markets are chosen
2. **Track performance** - See which markets perform well
3. **Optimize models** - Try different LLM models for better results
4. **Automate fully** - Set up cron jobs for hands-free operation
5. **Remove Google Sheets** - Once confident, remove sheets dependencies

## 📞 Support

- Check logs in terminal output
- Review backup files in `local_data/backups/`
- Check OpenRouter dashboard for API usage
- Consult the main README.md for general bot setup

---

**Happy Trading! 🚀**

