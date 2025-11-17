"""
Migration script to export Google Sheets data to local JSON storage.
This is a one-time script to transition from Google Sheets to local storage.
"""

import pandas as pd
from poly_utils.google_utils import get_spreadsheet
from poly_data.local_storage import LocalStorage
import sys
import traceback


def migrate_markets(spreadsheet, storage: LocalStorage):
    """Migrate All Markets sheet to local storage"""
    print("\n📥 Migrating All Markets...")
    try:
        wk = spreadsheet.worksheet("All Markets")
        df = pd.DataFrame(wk.get_all_records())
        df = df[df['question'] != ""].reset_index(drop=True)
        
        if len(df) > 0:
            storage.save_markets(df, backup=False)
            print(f"✓ Migrated {len(df)} markets")
            return True
        else:
            print("⚠ No markets found in sheet")
            return False
            
    except Exception as e:
        print(f"✗ Error migrating markets: {e}")
        traceback.print_exc()
        return False


def migrate_selected_markets(spreadsheet, storage: LocalStorage):
    """Migrate Selected Markets sheet to local storage"""
    print("\n📥 Migrating Selected Markets...")
    try:
        wk = spreadsheet.worksheet("Selected Markets")
        df = pd.DataFrame(wk.get_all_records())
        df = df[df['question'] != ""].reset_index(drop=True)
        
        if len(df) > 0:
            storage.save_selected_markets(df, backup=False)
            print(f"✓ Migrated {len(df)} selected markets")
            return True
        else:
            print("⚠ No selected markets found in sheet")
            return False
            
    except Exception as e:
        print(f"✗ Error migrating selected markets: {e}")
        traceback.print_exc()
        return False


def migrate_hyperparameters(spreadsheet, storage: LocalStorage):
    """Migrate Hyperparameters sheet to local storage"""
    print("\n📥 Migrating Hyperparameters...")
    try:
        wk = spreadsheet.worksheet("Hyperparameters")
        records = wk.get_all_records()
        
        hyperparams = {}
        current_type = None
        
        for r in records:
            # Update current_type only when we have a non-empty type value
            type_value = r.get('type', '')
            if type_value and str(type_value).strip() and str(type_value) != 'nan':
                current_type = str(type_value).strip()
            
            # Skip rows where we don't have a current_type set
            if current_type:
                # Convert numeric values to appropriate types
                value = r.get('value', '')
                try:
                    # Try to convert to float if it's numeric
                    if isinstance(value, str) and value.replace('.', '').replace('-', '').isdigit():
                        value = float(value)
                    elif isinstance(value, (int, float)):
                        value = float(value)
                except (ValueError, TypeError):
                    pass  # Keep as string if conversion fails
                
                param_name = r.get('param', '')
                if param_name:
                    hyperparams.setdefault(current_type, {})[param_name] = value
        
        if hyperparams:
            storage.save_hyperparameters(hyperparams, backup=False)
            print(f"✓ Migrated hyperparameters for {len(hyperparams)} types")
            for param_type, params in hyperparams.items():
                print(f"  - {param_type}: {len(params)} parameters")
            return True
        else:
            print("⚠ No hyperparameters found in sheet")
            return False
            
    except Exception as e:
        print(f"✗ Error migrating hyperparameters: {e}")
        traceback.print_exc()
        return False


def migrate_volatility_markets(spreadsheet, storage: LocalStorage):
    """Optionally migrate Volatility Markets sheet for reference"""
    print("\n📥 Migrating Volatility Markets (for reference)...")
    try:
        wk = spreadsheet.worksheet("Volatility Markets")
        df = pd.DataFrame(wk.get_all_records())
        df = df[df['question'] != ""].reset_index(drop=True)
        
        if len(df) > 0:
            # Save as a reference file
            volatility_file = storage.base_dir / "volatility_markets_reference.json"
            import json
            from datetime import datetime
            
            data = {
                'timestamp': datetime.now().isoformat(),
                'note': 'Historical reference from Google Sheets - not used by bot',
                'count': len(df),
                'markets': df.to_dict('records')
            }
            
            with open(volatility_file, 'w') as f:
                json.dump(data, f, indent=2, default=str)
            
            print(f"✓ Saved {len(df)} volatility markets as reference")
            return True
        else:
            print("⚠ No volatility markets found in sheet")
            return False
            
    except Exception as e:
        print(f"⚠ Could not migrate volatility markets (non-critical): {e}")
        return False


def verify_migration(storage: LocalStorage):
    """Verify that migration was successful"""
    print("\n🔍 Verifying migration...")
    
    status = storage.get_status()
    
    print(f"\nStorage location: {status['base_dir']}")
    print("\nFiles status:")
    
    all_good = True
    for name, info in status['files'].items():
        if info['exists']:
            print(f"✓ {name}: {info.get('count', 'N/A')} records (updated: {info.get('timestamp', 'unknown')})")
        else:
            print(f"✗ {name}: NOT FOUND")
            all_good = False
    
    return all_good


def main():
    """Main migration function"""
    print("=" * 60)
    print("🔄 Google Sheets to Local Storage Migration")
    print("=" * 60)
    
    # Check if we should proceed
    try:
        response = input("\nThis will export your Google Sheets data to local JSON files.\nContinue? (yes/no): ")
        if response.lower() not in ['yes', 'y']:
            print("Migration cancelled.")
            return
    except:
        # If running non-interactively, proceed
        pass
    
    # Initialize storage
    storage = LocalStorage()
    
    # Try to connect to Google Sheets
    print("\n📡 Connecting to Google Sheets...")
    try:
        spreadsheet = get_spreadsheet(read_only=True)
        print("✓ Connected to Google Sheets")
    except Exception as e:
        print(f"✗ Failed to connect to Google Sheets: {e}")
        print("\nMake sure you have:")
        print("1. SPREADSHEET_URL in your .env file")
        print("2. credentials.json in the project root (or use read_only=True for public sheets)")
        sys.exit(1)
    
    # Migrate each sheet
    results = {}
    results['markets'] = migrate_markets(spreadsheet, storage)
    results['selected'] = migrate_selected_markets(spreadsheet, storage)
    results['hyperparameters'] = migrate_hyperparameters(spreadsheet, storage)
    results['volatility'] = migrate_volatility_markets(spreadsheet, storage)
    
    # Verify migration
    verification_ok = verify_migration(storage)
    
    # Summary
    print("\n" + "=" * 60)
    print("📊 Migration Summary")
    print("=" * 60)
    
    for name, success in results.items():
        status = "✓" if success else "✗"
        print(f"{status} {name}")
    
    if verification_ok:
        print("\n✅ Migration completed successfully!")
        print(f"\nYour data is now in: {storage.base_dir.absolute()}")
        print("\nNext steps:")
        print("1. Test the bot with local storage: uv run python main.py")
        print("2. Update markets with: uv run python update_markets.py")
        print("3. Once confirmed working, you can remove Google Sheets dependencies")
    else:
        print("\n⚠ Migration completed with some issues. Please review above.")
    
    print("=" * 60)


if __name__ == "__main__":
    main()

