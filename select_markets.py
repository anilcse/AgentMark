"""
Interactive market selection script using LLM recommendations.
Selects best markets from available options and saves to local storage.
"""

import argparse
import sys
from typing import List, Dict, Any
import pandas as pd
from datetime import datetime
from dotenv import load_dotenv

# Load environment variables from .env file
load_dotenv()

from poly_data.local_storage import LocalStorage
from poly_data.llm_advisor import MarketAdvisor, OpenRouterClient


def load_available_markets(storage: LocalStorage) -> pd.DataFrame:
    """Load all available markets"""
    df = storage.load_markets()
    if len(df) == 0:
        print("❌ No markets found in local storage.")
        print("   Run 'python update_markets.py' first to fetch markets.")
        sys.exit(1)
    return df


def apply_hard_filters(df: pd.DataFrame, config: Dict[str, Any]) -> pd.DataFrame:
    """Apply hard constraint filters before LLM analysis"""
    print("\n🔍 Applying hard filters...")
    
    initial_count = len(df)
    
    # Filter by minimum reward
    min_reward = config.get('min_reward_per_100', 0.75)
    df = df[df['gm_reward_per_100'] >= min_reward]
    print(f"  • Reward >= ${min_reward}: {len(df)} markets")
    
    # Filter by maximum volatility
    max_vol = config.get('max_volatility_24h', 25.0)
    if '24_hour' in df.columns:
        df = df[df['24_hour'] <= max_vol]
        print(f"  • Volatility <= {max_vol}: {len(df)} markets")
    
    # Filter by spread range
    min_spread = config.get('min_spread', 0.01)
    max_spread = config.get('max_spread', 0.2)
    df = df[(df['spread'] >= min_spread) & (df['spread'] <= max_spread)]
    print(f"  • Spread {min_spread}-{max_spread}: {len(df)} markets")
    
    # Filter by price range (avoid extreme prices)
    preferred_min = config.get('preferred_price_min', 0.05)
    preferred_max = config.get('preferred_price_max', 0.95)
    df = df[(df['best_bid'] >= preferred_min) & (df['best_ask'] <= preferred_max)]
    print(f"  • Price range {preferred_min}-{preferred_max}: {len(df)} markets")
    
    print(f"\n✓ Filtered from {initial_count} to {len(df)} markets")
    return df


def display_recommendations(markets: List[Dict[str, Any]], detailed: bool = False):
    """Display market recommendations in a nice format"""
    print("\n" + "="*80)
    print("📊 RECOMMENDED MARKETS")
    print("="*80)
    
    for i, market in enumerate(markets, 1):
        print(f"\n{i}. {market.get('question', 'N/A')[:70]}")
        print(f"   Score: {market.get('llm_score', 0):.1f}/10 | "
              f"Reward: ${market.get('gm_reward_per_100', 0):.2f} | "
              f"Vol(24h): {market.get('24_hour', 'N/A')} | "
              f"Spread: {market.get('spread', 0):.3f}")
        
        if detailed and 'reasoning' in market:
            print(f"   Reasoning: {', '.join(market['reasoning'][:2])}")
        
        if 'param_type' in market:
            print(f"   Parameters: {market['param_type']} | "
                  f"Size: {market.get('trade_size', 20)}-{market.get('max_size', 100)}")


def save_selection(markets: List[Dict[str, Any]], storage: LocalStorage) -> bool:
    """Save selected markets to local storage"""
    if not markets:
        print("❌ No markets to save")
        return False
    
    # Convert to DataFrame
    df = pd.DataFrame(markets)
    
    # Add selection metadata
    df['selected_at'] = datetime.now().isoformat()
    df['selected_by'] = 'llm_advisor'
    
    # Save to storage
    success = storage.save_selected_markets(df)
    
    if success:
        print(f"\n✅ Saved {len(markets)} markets to local storage")
    
    return success


def interactive_mode(markets: List[Dict[str, Any]], storage: LocalStorage):
    """Interactive mode to review and confirm selections"""
    print("\n" + "="*80)
    print("🤔 REVIEW SELECTIONS")
    print("="*80)
    print("\nOptions:")
    print("  a - Accept all recommendations")
    print("  r - Remove specific markets")
    print("  v - View detailed analysis")
    print("  q - Quit without saving")
    
    while True:
        try:
            choice = input("\nYour choice: ").lower().strip()
        except (EOFError, KeyboardInterrupt):
            print("\n\nOperation cancelled.")
            return False
        
        if choice == 'a':
            return save_selection(markets, storage)
        
        elif choice == 'r':
            try:
                print("\nEnter market numbers to remove (comma-separated, e.g., 1,3,5):")
                to_remove = input("> ").strip()
                indices = [int(x.strip()) - 1 for x in to_remove.split(',')]
                markets = [m for i, m in enumerate(markets) if i not in indices]
                print(f"✓ Removed markets. {len(markets)} remaining.")
                display_recommendations(markets)
            except:
                print("Invalid input. Please try again.")
        
        elif choice == 'v':
            display_recommendations(markets, detailed=True)
        
        elif choice == 'q':
            print("Exiting without saving.")
            return False
        
        else:
            print("Invalid choice. Please try again.")


def main():
    parser = argparse.ArgumentParser(description='Select markets using LLM recommendations')
    parser.add_argument('--max-markets', type=int, default=10, 
                       help='Maximum number of markets to select (default: 10)')
    parser.add_argument('--model', choices=['fast', 'standard', 'advanced'], default='standard',
                       help='LLM model tier to use (default: standard)')
    parser.add_argument('--min-reward', type=float, default=0.75,
                       help='Minimum reward per $100 (default: 0.75)')
    parser.add_argument('--max-volatility', type=float, default=25.0,
                       help='Maximum 24h volatility (default: 25.0)')
    parser.add_argument('--auto', action='store_true',
                       help='Automatically save without confirmation')
    parser.add_argument('--detailed', action='store_true',
                       help='Show detailed analysis')
    
    args = parser.parse_args()
    
    print("="*80)
    print("🤖 POLYMAKER - LLM Market Selection")
    print("="*80)
    
    # Initialize storage and advisor
    storage = LocalStorage()
    
    try:
        advisor = MarketAdvisor()
        print(f"✓ Connected to OpenRouter (model: {args.model})")
    except ValueError as e:
        print(f"\n❌ Error: {e}")
        print("   Please set OPENROUTER_API_KEY in your .env file")
        sys.exit(1)
    
    # Load available markets
    print("\n📥 Loading available markets...")
    all_markets = load_available_markets(storage)
    print(f"✓ Loaded {len(all_markets)} total markets")
    
    # Apply hard filters
    config = {
        'min_reward_per_100': args.min_reward,
        'max_volatility_24h': args.max_volatility,
        'min_spread': 0.01,
        'max_spread': 0.2,
        'preferred_price_min': 0.05,
        'preferred_price_max': 0.95
    }
    
    filtered_df = apply_hard_filters(all_markets, config)
    
    if len(filtered_df) == 0:
        print("❌ No markets passed hard filters. Try relaxing constraints.")
        sys.exit(1)
    
    # Convert to list of dicts for LLM processing
    filtered_markets = filtered_df.to_dict('records')
    
    # LLM-based ranking
    print(f"\n🤖 Analyzing markets with LLM ({args.model} model)...")
    print("   This may take a minute...")
    
    try:
        # Get top recommendations
        top_markets = advisor.rank_markets(
            filtered_markets, 
            top_n=args.max_markets
        )
        
        if not top_markets:
            print("❌ No markets recommended by LLM")
            sys.exit(1)
        
        # Get trading parameters for each market
        print("\n⚙️  Getting trading parameters...")
        for market in top_markets:
            params = advisor.get_trading_parameters(market)
            market.update(params)
        
        # Display recommendations
        display_recommendations(top_markets, detailed=args.detailed)
        
        # Save or confirm
        if args.auto:
            save_selection(top_markets, storage)
        else:
            interactive_mode(top_markets, storage)
        
        print("\n✅ Market selection complete!")
        print("\nNext steps:")
        print("  1. Review selections in local_data/selected_markets.json")
        print("  2. Start trading: uv run python main.py")
        
    except Exception as e:
        print(f"\n❌ Error during market selection: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)


if __name__ == "__main__":
    main()

