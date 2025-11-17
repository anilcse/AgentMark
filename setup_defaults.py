"""
Quick setup script to create default hyperparameters.
Run this once to set up default trading parameters.
"""

from poly_data.local_storage import LocalStorage

def setup_default_hyperparameters():
    """Create default hyperparameters for trading"""
    
    print("🔧 Setting up default hyperparameters...")
    
    storage = LocalStorage()
    
    # Default trading parameters based on November successful runs
    hyperparams = {
        'conservative': {
            'stop_loss_threshold': -2.0,
            'take_profit_threshold': 3.0,
            'volatility_threshold': 12.0,
            'spread_threshold': 0.05,
            'sleep_period': 4
        },
        'moderate': {
            'stop_loss_threshold': -3.0,
            'take_profit_threshold': 2.5,
            'volatility_threshold': 15.0,
            'spread_threshold': 0.06,
            'sleep_period': 3
        },
        'aggressive': {
            'stop_loss_threshold': -4.0,
            'take_profit_threshold': 2.0,
            'volatility_threshold': 20.0,
            'spread_threshold': 0.08,
            'sleep_period': 2
        }
    }
    
    success = storage.save_hyperparameters(hyperparams)
    
    if success:
        print("\n✅ Hyperparameters saved successfully!")
        print("\nParameter types:")
        for param_type, params in hyperparams.items():
            print(f"\n  {param_type.upper()}:")
            for key, value in params.items():
                print(f"    • {key}: {value}")
        
        print("\n💡 Tip: Markets will be assigned one of these parameter types")
        print("   based on their characteristics (volatility, reward, etc.)")
        
        return True
    else:
        print("\n❌ Failed to save hyperparameters")
        return False


if __name__ == "__main__":
    success = setup_default_hyperparameters()
    
    if success:
        print("\n🎉 Setup complete! Next steps:")
        print("   1. python3 update_markets.py  (fetch markets)")
        print("   2. python3 select_markets.py  (select with LLM)")
        print("   3. python3 main.py            (start trading)")
    else:
        print("\n⚠️  Please check the error messages above")

