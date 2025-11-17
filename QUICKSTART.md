# 🚀 Quick Start Guide

## ✅ All Fixed and Ready!

The issue with empty selected markets has been fixed. You're ready to start!

## 📝 Step-by-Step Commands

### Step 1: Fetch Markets from Polymarket

```bash
python3 update_markets.py
```

**What it does:**
- Fetches all markets from Polymarket API
- Calculates rewards and volatility for each
- Saves to `local_data/all_markets.json`

**Note:** This takes 5-10 minutes. You'll see:
- "Got all Markets" 
- "Got all Results"
- "Got all orderbook"
- Progress messages as it processes

**Let it run until completion!** ☕️

### Step 2: Select Best Markets with AI

```bash
python3 select_markets.py --model fast --max-markets 10 --auto
```

**What it does:**
- Filters markets by reward, volatility, spread
- Uses FREE AI model to rank them
- Picks top 10 markets for you
- Saves to `local_data/selected_markets.json`

**Takes:** 1-2 minutes  
**Cost:** $0 (using free Gemini model!)

### Step 3: Start Trading

```bash
python3 main.py
```

Your bot starts trading! 🎉

## 🐛 The Fix

**Problem:** First-time run failed because `selected_markets.json` didn't exist yet.

**Solution:** Updated `data_updater/find_markets.py` to handle empty selected markets gracefully.

**Verified:** ✅ Tested and working!

## 💡 Pro Tips

### Use the Free Model (Recommended)
```bash
# FREE and works great for daily selection
python3 select_markets.py --model fast --max-markets 10 --auto
```

### Interactive Mode (Review Before Saving)
```bash
# Remove --auto to review selections first
python3 select_markets.py --model fast --max-markets 10
```

### Different Filter Criteria
```bash
# More conservative (higher reward, lower volatility)
python3 select_markets.py \
  --model fast \
  --min-reward 1.5 \
  --max-volatility 15.0 \
  --max-markets 5 \
  --auto
```

### Use Better Model (Costs ~$0.10)
```bash
# For weekly re-evaluation with better analysis
python3 select_markets.py --model standard --max-markets 10 --detailed
```

## 🔍 Check Progress

### While update_markets.py is running:
```bash
# In another terminal, check if data is being saved
ls -lh local_data/
cat local_data/all_markets.json | python3 -m json.tool | head -20
```

### After each step:
```bash
# Verify everything is ready
python3 check_setup.py
```

## ⚡ Quick Test (Before Full Run)

Test that everything works without waiting:

```bash
python3 -c "
from poly_data.local_storage import get_storage_status
import json
status = get_storage_status()
print(json.dumps(status, indent=2))
"
```

## 🆘 Troubleshooting

### If update_markets.py is slow:
- **It's normal!** Takes 5-10 minutes to fetch 100+ markets
- Each market needs orderbook data and volatility calculations
- Be patient and let it complete

### If update_markets.py fails:
- Check internet connection
- Check `PK` and `BROWSER_ADDRESS` in `.env`
- Try running again (API might be temporarily down)

### If select_markets.py fails:
- Make sure `update_markets.py` completed successfully first
- Check `local_data/all_markets.json` exists
- Verify `OPENROUTER_API_KEY` is correct
- Try `--model standard` instead of `fast`

### Still having issues?
```bash
# Run the setup checker
python3 check_setup.py

# Check what files exist
ls -lh local_data/

# View recent changes
git status
```

## 📊 Expected File Structure

After step 1 (update_markets.py):
```
local_data/
├── all_markets.json          ✅ (should be large, 100+ KB)
├── hyperparameters.json       ✅ (already created)
└── backups/                   (auto-created)
```

After step 2 (select_markets.py):
```
local_data/
├── all_markets.json           ✅
├── selected_markets.json      ✅ (new!)
├── hyperparameters.json       ✅
└── backups/
    └── all_markets_*.json     (auto-backups)
```

## 🎯 What Each File Contains

**all_markets.json:**
- All ~100-200 markets from Polymarket
- Reward data, volatility metrics, spreads
- Used as source for selection

**selected_markets.json:**
- Your top 10 selected markets
- With LLM scores and rankings
- Trading parameters for each
- Used by main.py for trading

**hyperparameters.json:**
- 3 strategy types: conservative, moderate, aggressive
- Stop-loss, take-profit, volatility thresholds
- Applied based on market characteristics

## ⏱️ Time Estimates

| Step | Command | Time | Cost |
|------|---------|------|------|
| 1 | `update_markets.py` | 5-10 min | $0 |
| 2 | `select_markets.py --model fast` | 1-2 min | $0 |
| 3 | `main.py` | Continuous | $0 |
| **Total** | **First run** | **10-15 min** | **$0** |

## 🔄 Daily Routine (Optional)

```bash
# Update markets once per day
python3 update_markets.py

# Re-select best markets (FREE with fast model)
python3 select_markets.py --model fast --max-markets 10 --auto

# Bot automatically picks up new selections on next cycle
```

## 🎉 You're All Set!

Just run the 3 commands in order and you'll be trading!

```bash
# 1. Get markets (one time, 5-10 min)
python3 update_markets.py

# 2. Select with AI (one time, 1-2 min, FREE)
python3 select_markets.py --model fast --max-markets 10 --auto

# 3. Start trading (continuous)
python3 main.py
```

**Ready? Let's go!** 🚀

