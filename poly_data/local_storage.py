"""
Local storage module for managing market data, selections, and hyperparameters.
Replaces Google Sheets dependency with JSON-based local storage.
"""

import json
import os
import pandas as pd
from pathlib import Path
from datetime import datetime
from typing import Dict, Any, Tuple, Optional
import shutil


class LocalStorage:
    """Manages local JSON storage for market data and configuration"""
    
    def __init__(self, base_dir: str = "local_data"):
        self.base_dir = Path(base_dir)
        self.base_dir.mkdir(exist_ok=True)
        
        # Define file paths
        self.markets_file = self.base_dir / "all_markets.json"
        self.selected_file = self.base_dir / "selected_markets.json"
        self.hyperparams_file = self.base_dir / "hyperparameters.json"
        self.metadata_file = self.base_dir / "market_metadata.json"
        self.backups_dir = self.base_dir / "backups"
        self.backups_dir.mkdir(exist_ok=True)
    
    def _backup_file(self, filepath: Path):
        """Create a timestamped backup of a file"""
        if filepath.exists():
            timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
            backup_name = f"{filepath.stem}_{timestamp}{filepath.suffix}"
            backup_path = self.backups_dir / backup_name
            shutil.copy2(filepath, backup_path)
            
            # Keep only last 10 backups per file
            backups = sorted(self.backups_dir.glob(f"{filepath.stem}_*{filepath.suffix}"))
            if len(backups) > 10:
                for old_backup in backups[:-10]:
                    old_backup.unlink()
    
    def save_markets(self, df: pd.DataFrame, backup: bool = True) -> bool:
        """
        Save all markets data to local JSON
        
        Args:
            df: DataFrame with market data
            backup: Whether to create a backup before saving
            
        Returns:
            True if successful, False otherwise
        """
        try:
            if backup and self.markets_file.exists():
                self._backup_file(self.markets_file)
            
            # Convert DataFrame to JSON-serializable format
            data = {
                'timestamp': datetime.now().isoformat(),
                'count': len(df),
                'markets': df.to_dict('records')
            }
            
            with open(self.markets_file, 'w') as f:
                json.dump(data, f, indent=2, default=str)
            
            print(f"✓ Saved {len(df)} markets to {self.markets_file}")
            return True
            
        except Exception as e:
            print(f"✗ Error saving markets: {e}")
            return False
    
    def load_markets(self) -> pd.DataFrame:
        """
        Load all markets from local JSON
        
        Returns:
            DataFrame with market data, or empty DataFrame if file doesn't exist
        """
        try:
            if not self.markets_file.exists():
                print(f"⚠ Markets file not found: {self.markets_file}")
                return pd.DataFrame()
            
            with open(self.markets_file, 'r') as f:
                data = json.load(f)
            
            df = pd.DataFrame(data['markets'])
            print(f"✓ Loaded {len(df)} markets from {self.markets_file} (updated: {data.get('timestamp', 'unknown')})")
            return df
            
        except Exception as e:
            print(f"✗ Error loading markets: {e}")
            return pd.DataFrame()
    
    def save_selected_markets(self, df: pd.DataFrame, backup: bool = True) -> bool:
        """
        Save selected markets to local JSON
        
        Args:
            df: DataFrame with selected market data
            backup: Whether to create a backup before saving
            
        Returns:
            True if successful, False otherwise
        """
        try:
            if backup and self.selected_file.exists():
                self._backup_file(self.selected_file)
            
            data = {
                'timestamp': datetime.now().isoformat(),
                'count': len(df),
                'markets': df.to_dict('records')
            }
            
            with open(self.selected_file, 'w') as f:
                json.dump(data, f, indent=2, default=str)
            
            print(f"✓ Saved {len(df)} selected markets to {self.selected_file}")
            return True
            
        except Exception as e:
            print(f"✗ Error saving selected markets: {e}")
            return False
    
    def load_selected_markets(self) -> pd.DataFrame:
        """
        Load selected markets from local JSON
        
        Returns:
            DataFrame with selected market data, or empty DataFrame if file doesn't exist
        """
        try:
            if not self.selected_file.exists():
                print(f"⚠ Selected markets file not found: {self.selected_file}")
                return pd.DataFrame()
            
            with open(self.selected_file, 'r') as f:
                data = json.load(f)
            
            df = pd.DataFrame(data['markets'])
            print(f"✓ Loaded {len(df)} selected markets from {self.selected_file}")
            return df
            
        except Exception as e:
            print(f"✗ Error loading selected markets: {e}")
            return pd.DataFrame()
    
    def save_hyperparameters(self, params: Dict[str, Dict[str, Any]], backup: bool = True) -> bool:
        """
        Save hyperparameters to local JSON
        
        Args:
            params: Dictionary of hyperparameters by type
            backup: Whether to create a backup before saving
            
        Returns:
            True if successful, False otherwise
        """
        try:
            if backup and self.hyperparams_file.exists():
                self._backup_file(self.hyperparams_file)
            
            data = {
                'timestamp': datetime.now().isoformat(),
                'parameters': params
            }
            
            with open(self.hyperparams_file, 'w') as f:
                json.dump(data, f, indent=2, default=str)
            
            print(f"✓ Saved hyperparameters to {self.hyperparams_file}")
            return True
            
        except Exception as e:
            print(f"✗ Error saving hyperparameters: {e}")
            return False
    
    def load_hyperparameters(self) -> Dict[str, Dict[str, Any]]:
        """
        Load hyperparameters from local JSON
        
        Returns:
            Dictionary of hyperparameters by type, or empty dict if file doesn't exist
        """
        try:
            if not self.hyperparams_file.exists():
                print(f"⚠ Hyperparameters file not found: {self.hyperparams_file}")
                return {}
            
            with open(self.hyperparams_file, 'r') as f:
                data = json.load(f)
            
            params = data.get('parameters', {})
            print(f"✓ Loaded hyperparameters from {self.hyperparams_file}")
            return params
            
        except Exception as e:
            print(f"✗ Error loading hyperparameters: {e}")
            return {}
    
    def save_metadata(self, metadata: Dict[str, Any]) -> bool:
        """
        Save market metadata (performance tracking, etc.)
        
        Args:
            metadata: Dictionary with metadata
            
        Returns:
            True if successful, False otherwise
        """
        try:
            # Load existing metadata
            existing = {}
            if self.metadata_file.exists():
                with open(self.metadata_file, 'r') as f:
                    existing = json.load(f)
            
            # Merge with new metadata
            existing.update(metadata)
            existing['last_updated'] = datetime.now().isoformat()
            
            with open(self.metadata_file, 'w') as f:
                json.dump(existing, f, indent=2, default=str)
            
            return True
            
        except Exception as e:
            print(f"✗ Error saving metadata: {e}")
            return False
    
    def load_metadata(self) -> Dict[str, Any]:
        """
        Load market metadata
        
        Returns:
            Dictionary with metadata, or empty dict if file doesn't exist
        """
        try:
            if not self.metadata_file.exists():
                return {}
            
            with open(self.metadata_file, 'r') as f:
                return json.load(f)
                
        except Exception as e:
            print(f"✗ Error loading metadata: {e}")
            return {}
    
    def get_status(self) -> Dict[str, Any]:
        """
        Get status of local storage
        
        Returns:
            Dictionary with file counts and timestamps
        """
        status = {
            'base_dir': str(self.base_dir.absolute()),
            'files': {}
        }
        
        files = [
            ('all_markets', self.markets_file),
            ('selected_markets', self.selected_file),
            ('hyperparameters', self.hyperparams_file),
            ('metadata', self.metadata_file)
        ]
        
        for name, filepath in files:
            if filepath.exists():
                with open(filepath, 'r') as f:
                    data = json.load(f)
                status['files'][name] = {
                    'exists': True,
                    'timestamp': data.get('timestamp', 'unknown'),
                    'count': data.get('count', 'N/A')
                }
            else:
                status['files'][name] = {'exists': False}
        
        return status


# Convenience functions for backward compatibility
_storage = LocalStorage()

def save_markets(df: pd.DataFrame) -> bool:
    """Save all markets data"""
    return _storage.save_markets(df)

def load_markets() -> pd.DataFrame:
    """Load all markets data"""
    return _storage.load_markets()

def save_selected_markets(df: pd.DataFrame) -> bool:
    """Save selected markets"""
    return _storage.save_selected_markets(df)

def load_selected_markets() -> pd.DataFrame:
    """Load selected markets"""
    return _storage.load_selected_markets()

def save_hyperparameters(params: Dict[str, Dict[str, Any]]) -> bool:
    """Save hyperparameters"""
    return _storage.save_hyperparameters(params)

def load_hyperparameters() -> Dict[str, Dict[str, Any]]:
    """Load hyperparameters"""
    return _storage.load_hyperparameters()

def get_storage_status() -> Dict[str, Any]:
    """Get storage status"""
    return _storage.get_status()

