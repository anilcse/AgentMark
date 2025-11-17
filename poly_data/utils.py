import json
from poly_utils.google_utils import get_spreadsheet
import pandas as pd 
import os

def pretty_print(txt, dic):
    print("\n", txt, json.dumps(dic, indent=4))

def get_sheet_df(read_only=None, use_local=None):
    """
    Get sheet data from either Google Sheets or local storage
    
    Args:
        read_only (bool): If None, auto-detects based on credentials availability (for sheets mode)
        use_local (bool): If True, uses local storage. If None, auto-detects based on USE_LOCAL_STORAGE env var
    
    Returns:
        tuple: (merged_df, hyperparams_dict)
    """
    # Auto-detect storage mode
    if use_local is None:
        use_local_env = os.getenv('USE_LOCAL_STORAGE', 'false').lower()
        use_local = use_local_env in ['true', '1', 'yes']
    
    if use_local:
        return _get_local_df()
    else:
        return _get_google_sheets_df(read_only)


def _get_local_df():
    """Get data from local storage"""
    from poly_data.local_storage import LocalStorage
    
    storage = LocalStorage()
    
    # Load selected markets
    sel_df = storage.load_selected_markets()
    if len(sel_df) == 0:
        print("⚠ Warning: No selected markets found in local storage")
        return pd.DataFrame(), {}
    
    # Load all markets
    all_df = storage.load_markets()
    if len(all_df) == 0:
        print("⚠ Warning: No markets found in local storage")
        return pd.DataFrame(), {}
    
    # Start with all_markets (has all required columns) and filter to selected markets
    if 'question' not in sel_df.columns:
        print("⚠ Warning: Selected markets missing 'question' column")
        return pd.DataFrame(), {}
    
    # Filter all_markets to only include selected markets
    selected_questions = sel_df['question'].unique()
    result = all_df[all_df['question'].isin(selected_questions)].copy()
    
    if len(result) == 0:
        print("⚠ Warning: No matching markets found between selected and all markets")
        return pd.DataFrame(), {}
    
    # Add any extra columns from selected_markets (like llm_score, param_type, trade_size, etc.)
    # that aren't in all_markets
    for col in sel_df.columns:
        if col not in result.columns and col != 'question':
            # Create a mapping from question to the column value
            sel_dict = dict(zip(sel_df['question'], sel_df[col]))
            result[col] = result['question'].map(sel_dict)
    
    # Load hyperparameters
    hyperparams = storage.load_hyperparameters()
    if not hyperparams:
        print("⚠ Warning: No hyperparameters found in local storage")
    
    print(f"✓ Loaded from local storage: {len(result)} markets, {len(hyperparams)} param types")
    return result, hyperparams


def _get_google_sheets_df(read_only=None):
    """Get data from Google Sheets (original implementation)"""
    all = 'All Markets'
    sel = 'Selected Markets'

    # Auto-detect read-only mode if not specified
    if read_only is None:
        creds_file = 'credentials.json' if os.path.exists('credentials.json') else '../credentials.json'
        read_only = not os.path.exists(creds_file)
        if read_only:
            print("No credentials found, using read-only mode")

    try:
        spreadsheet = get_spreadsheet(read_only=read_only)
    except FileNotFoundError:
        print("No credentials found, falling back to read-only mode")
        spreadsheet = get_spreadsheet(read_only=True)

    wk = spreadsheet.worksheet(sel)
    df = pd.DataFrame(wk.get_all_records())
    df = df[df['question'] != ""].reset_index(drop=True)

    wk2 = spreadsheet.worksheet(all)
    df2 = pd.DataFrame(wk2.get_all_records())
    df2 = df2[df2['question'] != ""].reset_index(drop=True)

    result = df.merge(df2, on='question', how='inner')

    wk_p = spreadsheet.worksheet('Hyperparameters')
    records = wk_p.get_all_records()
    hyperparams, current_type = {}, None

    for r in records:
        # Update current_type only when we have a non-empty type value
        # Handle both string and NaN values from pandas
        type_value = r['type']
        if type_value and str(type_value).strip() and str(type_value) != 'nan':
            current_type = str(type_value).strip()
        
        # Skip rows where we don't have a current_type set
        if current_type:
            # Convert numeric values to appropriate types
            value = r['value']
            try:
                # Try to convert to float if it's numeric
                if isinstance(value, str) and value.replace('.', '').replace('-', '').isdigit():
                    value = float(value)
                elif isinstance(value, (int, float)):
                    value = float(value)
            except (ValueError, TypeError):
                pass  # Keep as string if conversion fails
            
            hyperparams.setdefault(current_type, {})[r['param']] = value

    print(f"✓ Loaded from Google Sheets: {len(result)} markets, {len(hyperparams)} param types")
    return result, hyperparams
