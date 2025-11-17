"""
Quick setup checker to verify local storage and LLM configuration.
Run this before starting the bot to ensure everything is configured correctly.
"""

import os
import sys
from pathlib import Path


def check_env_vars():
    """Check if required environment variables are set"""
    print("🔍 Checking environment variables...")
    
    required = {
        'PK': 'Polymarket private key',
        'BROWSER_ADDRESS': 'Wallet address'
    }
    
    optional = {
        'USE_LOCAL_STORAGE': 'Storage mode (true/false)',
        'OPENROUTER_API_KEY': 'OpenRouter API key for LLM',
        'LLM_MODEL_FAST': 'Fast LLM model',
        'LLM_MODEL_STANDARD': 'Standard LLM model',
        'SPREADSHEET_URL': 'Google Sheets URL (if not using local)'
    }
    
    issues = []
    
    # Check required
    for var, desc in required.items():
        value = os.getenv(var)
        if not value:
            print(f"  ❌ {var} - {desc} - NOT SET")
            issues.append(f"Missing required variable: {var}")
        else:
            masked = value[:10] + '...' if len(value) > 10 else '***'
            print(f"  ✅ {var} - {desc} - {masked}")
    
    # Check optional
    for var, desc in optional.items():
        value = os.getenv(var)
        if value:
            if var == 'OPENROUTER_API_KEY':
                masked = value[:15] + '...' if len(value) > 15 else '***'
                print(f"  ✅ {var} - {desc} - {masked}")
            else:
                print(f"  ✅ {var} - {desc} - {value}")
        else:
            print(f"  ⚠️  {var} - {desc} - not set (optional)")
    
    return issues


def check_storage_mode():
    """Check which storage mode is active"""
    print("\n📦 Checking storage mode...")
    
    use_local = os.getenv('USE_LOCAL_STORAGE', 'false').lower() in ['true', '1', 'yes']
    
    if use_local:
        print("  ✅ Mode: LOCAL STORAGE")
        return 'local'
    else:
        print("  ✅ Mode: GOOGLE SHEETS")
        return 'sheets'


def check_local_storage():
    """Check local storage files"""
    print("\n💾 Checking local storage...")
    
    local_data_dir = Path('local_data')
    
    if not local_data_dir.exists():
        print("  ⚠️  local_data/ directory doesn't exist")
        print("     It will be created automatically on first use")
        return []
    
    print(f"  ✅ Directory exists: {local_data_dir.absolute()}")
    
    files = {
        'all_markets.json': 'All available markets',
        'selected_markets.json': 'Selected markets for trading',
        'hyperparameters.json': 'Trading parameters'
    }
    
    issues = []
    
    for filename, desc in files.items():
        filepath = local_data_dir / filename
        if filepath.exists():
            size = filepath.stat().st_size
            print(f"  ✅ {filename} - {desc} ({size:,} bytes)")
        else:
            print(f"  ⚠️  {filename} - {desc} - NOT FOUND")
            issues.append(f"Missing file: {filename}")
    
    return issues


def check_llm_config():
    """Check LLM configuration"""
    print("\n🤖 Checking LLM configuration...")
    
    api_key = os.getenv('OPENROUTER_API_KEY')
    
    if not api_key:
        print("  ⚠️  OPENROUTER_API_KEY not set")
        print("     LLM market selection will not work")
        print("     Get your key from: https://openrouter.ai/keys")
        return ['OPENROUTER_API_KEY not set']
    
    print(f"  ✅ API key set: {api_key[:15]}...")
    
    # Check model configuration
    models = {
        'fast': os.getenv('LLM_MODEL_FAST', 'google/gemini-flash-1.5'),
        'standard': os.getenv('LLM_MODEL_STANDARD', 'anthropic/claude-3-sonnet'),
        'advanced': os.getenv('LLM_MODEL_ADVANCED', 'anthropic/claude-3-opus')
    }
    
    print("  Model configuration:")
    for tier, model in models.items():
        print(f"    • {tier}: {model}")
    
    return []


def check_dependencies():
    """Check if required packages are installed"""
    print("\n📦 Checking dependencies...")
    
    required_packages = {
        'openai': 'OpenRouter/LLM support',
        'pandas': 'Data processing',
        'dotenv': 'Environment variables'
    }
    
    issues = []
    
    for package, desc in required_packages.items():
        try:
            __import__(package.replace('-', '_'))
            print(f"  ✅ {package} - {desc}")
        except ImportError:
            print(f"  ❌ {package} - {desc} - NOT INSTALLED")
            issues.append(f"Missing package: {package}")
    
    return issues


def check_google_sheets():
    """Check Google Sheets configuration"""
    print("\n📊 Checking Google Sheets (if using)...")
    
    use_local = os.getenv('USE_LOCAL_STORAGE', 'false').lower() in ['true', '1', 'yes']
    
    if use_local:
        print("  ℹ️  Using local storage - Google Sheets not needed")
        return []
    
    issues = []
    
    # Check credentials file
    if Path('credentials.json').exists():
        print("  ✅ credentials.json found")
    else:
        print("  ⚠️  credentials.json not found")
        print("     Will attempt read-only access")
    
    # Check spreadsheet URL
    spreadsheet_url = os.getenv('SPREADSHEET_URL')
    if spreadsheet_url:
        print(f"  ✅ SPREADSHEET_URL set")
    else:
        print("  ❌ SPREADSHEET_URL not set")
        issues.append("SPREADSHEET_URL not set")
    
    return issues


def print_recommendations(all_issues):
    """Print recommendations based on issues found"""
    if not all_issues:
        return
    
    print("\n" + "="*80)
    print("⚠️  RECOMMENDATIONS")
    print("="*80)
    
    for issue in all_issues:
        print(f"  • {issue}")
    
    print("\nTo fix these issues:")
    print("  1. Update your .env file with missing variables")
    print("  2. Run 'uv sync' to install missing packages")
    print("  3. Run 'python update_markets.py' to fetch market data")
    print("  4. Run 'python select_markets.py' to select markets with LLM")


def main():
    """Main setup checker"""
    print("="*80)
    print("🔧 POLYMAKER SETUP CHECKER")
    print("="*80)
    
    # Load .env file
    try:
        from dotenv import load_dotenv
        load_dotenv()
        print("✅ Loaded .env file\n")
    except ImportError:
        print("⚠️  python-dotenv not installed, skipping .env file\n")
    
    all_issues = []
    
    # Run all checks
    all_issues.extend(check_env_vars())
    storage_mode = check_storage_mode()
    
    if storage_mode == 'local':
        all_issues.extend(check_local_storage())
        all_issues.extend(check_llm_config())
    else:
        all_issues.extend(check_google_sheets())
    
    all_issues.extend(check_dependencies())
    
    # Summary
    print("\n" + "="*80)
    if not all_issues:
        print("✅ ALL CHECKS PASSED!")
        print("="*80)
        print("\nYou're ready to go! Next steps:")
        
        if storage_mode == 'local':
            print("  1. Update markets: uv run python update_markets.py")
            print("  2. Select markets: uv run python select_markets.py")
            print("  3. Start trading: uv run python main.py")
        else:
            print("  1. Update markets in Google Sheets")
            print("  2. Start trading: uv run python main.py")
        
        sys.exit(0)
    else:
        print(f"⚠️  FOUND {len(all_issues)} ISSUE(S)")
        print("="*80)
        print_recommendations(all_issues)
        sys.exit(1)


if __name__ == "__main__":
    main()

