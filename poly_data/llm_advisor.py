"""
LLM Advisory module for market selection using OpenRouter.
Provides intelligent market analysis and recommendations.
"""

import os
import json
import time
from typing import Dict, List, Any, Optional, Tuple
from datetime import datetime
import pandas as pd
from openai import OpenAI


class OpenRouterClient:
    """Client for OpenRouter API with fallback support"""
    
    def __init__(self):
        self.api_key = os.getenv('OPENROUTER_API_KEY')
        if not self.api_key:
            raise ValueError("OPENROUTER_API_KEY not found in environment variables")
        
        self.client = OpenAI(
            base_url="https://openrouter.ai/api/v1",
            api_key=self.api_key
        )
        
        # Model configuration
        self.models = {
            'fast': os.getenv('LLM_MODEL_FAST', 'google/gemini-2.0-flash-exp:free'),
            'standard': os.getenv('LLM_MODEL_STANDARD', 'anthropic/claude-3.5-sonnet'),
            'advanced': os.getenv('LLM_MODEL_ADVANCED', 'anthropic/claude-3-opus')
        }
        
        # Fallback models
        fallback_str = os.getenv('LLM_FALLBACK_MODELS', '["openai/gpt-4-turbo"]')
        try:
            # Handle both JSON array format and comma-separated string
            if fallback_str.strip().startswith('['):
                # JSON array format
                self.fallback_models = json.loads(fallback_str)
            else:
                # Comma-separated format (more shell-safe)
                self.fallback_models = [m.strip().strip('"\'') for m in fallback_str.split(',') if m.strip()]
        except (json.JSONDecodeError, ValueError) as e:
            # Default fallback models if parsing fails
            print(f"⚠️  Warning: Could not parse LLM_FALLBACK_MODELS, using defaults: {e}")
            self.fallback_models = ["openai/gpt-4-turbo", "anthropic/claude-3-sonnet"]
        
        # Optional OpenRouter headers
        self.site_url = os.getenv('OPENROUTER_SITE_URL', '')
        self.app_name = os.getenv('OPENROUTER_APP_NAME', 'PolyMaker')
        
        # Rate limiting
        self.last_call_time = 0
        self.min_call_interval = 0.5  # seconds between calls
    
    def call(self, 
             prompt: str, 
             model: str = None, 
             temperature: float = 0.7,
             max_tokens: int = 2000,
             response_format: str = None) -> str:
        """
        Make a call to OpenRouter API
        
        Args:
            prompt: The prompt to send
            model: Model name (or tier: 'fast', 'standard', 'advanced')
            temperature: Temperature for sampling
            max_tokens: Maximum tokens in response
            response_format: Optional format ('json' for JSON mode)
            
        Returns:
            Response text from the model
        """
        # Rate limiting
        elapsed = time.time() - self.last_call_time
        if elapsed < self.min_call_interval:
            time.sleep(self.min_call_interval - elapsed)
        
        # Resolve model tier to actual model
        if model in self.models:
            model = self.models[model]
        elif model is None:
            model = self.models['standard']
        
        # Prepare extra headers
        extra_headers = {}
        if self.site_url:
            extra_headers['HTTP-Referer'] = self.site_url
        if self.app_name:
            extra_headers['X-Title'] = self.app_name
        
        # Prepare request
        messages = [{"role": "user", "content": prompt}]
        
        kwargs = {
            "model": model,
            "messages": messages,
            "temperature": temperature,
            "max_tokens": max_tokens
        }
        
        if extra_headers:
            kwargs["extra_headers"] = extra_headers
        
        if response_format == 'json':
            kwargs["response_format"] = {"type": "json_object"}
        
        # Try main model, then fallbacks
        models_to_try = [model] + self.fallback_models
        
        for try_model in models_to_try:
            try:
                kwargs["model"] = try_model
                response = self.client.chat.completions.create(**kwargs)
                self.last_call_time = time.time()
                return response.choices[0].message.content
                
            except Exception as e:
                print(f"⚠ Error with model {try_model}: {e}")
                if try_model == models_to_try[-1]:
                    raise Exception(f"All models failed. Last error: {e}")
                continue
        
        raise Exception("Failed to get response from any model")


class MarketAdvisor:
    """LLM-based market advisor for intelligent market selection"""
    
    def __init__(self, client: OpenRouterClient = None):
        self.client = client or OpenRouterClient()
    
    def analyze_single_market(self, market: Dict[str, Any], portfolio: Dict = None) -> Dict[str, Any]:
        """
        Analyze a single market and provide recommendations
        
        Args:
            market: Market data dictionary
            portfolio: Optional current portfolio state
            
        Returns:
            Dictionary with analysis results
        """
        portfolio = portfolio or {}
        
        prompt = f"""You are an expert prediction market trader analyzing a Polymarket opportunity.

Market Details:
- Question: {market.get('question', 'N/A')}
- Outcomes: {market.get('answer1', 'N/A')} vs {market.get('answer2', 'N/A')}
- Current Price: Bid {market.get('best_bid', 0):.3f} - Ask {market.get('best_ask', 0):.3f} (spread: {market.get('spread', 0):.3f})
- Daily Rewards: ${market.get('rewards_daily_rate', 0):.2f}
- Reward per $100: ${market.get('gm_reward_per_100', 0):.2f}
- Volatility (3h/24h/7d): {market.get('3_hour', 'N/A')}/{market.get('24_hour', 'N/A')}/{market.get('7_day', 'N/A')}
- Min Size: {market.get('min_size', 0)}, Max Spread: {market.get('max_spread', 0)}%

Analyze this market and provide:
1. quality_score: A score from 0-10 (number)
2. risk_level: 'low', 'medium', or 'high' (string)
3. recommendation: 'select', 'skip', or 'monitor' (string)
4. reasoning: 2-3 key points explaining your decision (list of strings)
5. concerns: Any red flags or concerns (list of strings, can be empty)

Respond in valid JSON format with these exact keys."""

        try:
            response = self.client.call(prompt, model='standard', temperature=0.5, response_format='json')
            result = json.loads(response)
            result['market_question'] = market.get('question', 'N/A')
            return result
        except Exception as e:
            print(f"Error analyzing market: {e}")
            return {
                'quality_score': 5,
                'risk_level': 'medium',
                'recommendation': 'skip',
                'reasoning': ['Error in analysis'],
                'concerns': [str(e)],
                'market_question': market.get('question', 'N/A')
            }
    
    def batch_filter_markets(self, markets: List[Dict[str, Any]], max_markets: int = 20) -> List[str]:
        """
        Quick filter to identify promising markets from a large list
        
        Args:
            markets: List of market dictionaries
            max_markets: Maximum number of markets to return
            
        Returns:
            List of market questions that passed the filter
        """
        # Prepare summary data
        market_summaries = []
        for i, m in enumerate(markets[:100]):  # Limit to first 100 for quick filtering
            summary = (f"{i}. {m.get('question', 'N/A')[:80]} | "
                      f"Reward: ${m.get('gm_reward_per_100', 0):.2f} | "
                      f"Vol: {m.get('24_hour', 'N/A')} | "
                      f"Spread: {m.get('spread', 0):.3f}")
            market_summaries.append(summary)
        
        prompt = f"""You are selecting promising markets for a market making bot from {len(markets)} options.

Markets (showing {len(market_summaries)}):
{chr(10).join(market_summaries)}

Selection Criteria:
- High reward/risk ratio (reward > $1.0 preferred)
- Low volatility (24h < 20 preferred)
- Reasonable spreads (0.01 - 0.15)
- Diverse topics (avoid clustering)
- Stable price ranges (0.1-0.9 preferred)

Select the top {max_markets} market numbers that are most promising for market making.

Respond in JSON format:
{{
  "selected_indices": [list of numbers],
  "reasoning": "brief explanation"
}}"""

        try:
            response = self.client.call(prompt, model='fast', temperature=0.3, response_format='json')
            result = json.loads(response)
            selected_indices = result.get('selected_indices', [])
            
            # Return questions of selected markets
            selected_questions = []
            for idx in selected_indices:
                if 0 <= idx < len(markets):
                    selected_questions.append(markets[idx].get('question'))
            
            print(f"✓ Filtered to {len(selected_questions)} markets: {result.get('reasoning', '')}")
            return selected_questions
            
        except Exception as e:
            print(f"Error in batch filtering: {e}")
            # Fallback: return top markets by reward
            sorted_markets = sorted(markets, key=lambda x: x.get('gm_reward_per_100', 0), reverse=True)
            return [m.get('question') for m in sorted_markets[:max_markets]]
    
    def rank_markets(self, 
                     markets: List[Dict[str, Any]], 
                     top_n: int = 10,
                     portfolio: Dict = None) -> List[Dict[str, Any]]:
        """
        Rank markets and return top recommendations
        
        Args:
            markets: List of market dictionaries (pre-filtered)
            top_n: Number of top markets to return
            portfolio: Optional current portfolio state
            
        Returns:
            List of market dictionaries with added 'llm_score' field
        """
        portfolio = portfolio or {}
        
        # Prepare market summaries for ranking
        market_summaries = []
        for i, m in enumerate(markets):
            summary = {
                'index': i,
                'question': m.get('question', 'N/A')[:100],
                'reward': m.get('gm_reward_per_100', 0),
                'volatility_24h': m.get('24_hour', 999),
                'spread': m.get('spread', 0),
                'best_bid': m.get('best_bid', 0),
                'best_ask': m.get('best_ask', 0)
            }
            market_summaries.append(summary)
        
        prompt = f"""You are ranking {len(markets)} pre-filtered prediction markets for a market making bot.

Markets:
{json.dumps(market_summaries, indent=2)}

Ranking Criteria (in order of importance):
1. Reward/Risk ratio (high reward, low volatility)
2. Tight spreads for efficient market making
3. Price stability (prefer 0.15-0.85 range)
4. Topic diversity (avoid similar questions)
5. Sufficient liquidity

Current Portfolio: {len(portfolio.get('positions', []))} positions

Provide the top {top_n} market indices ranked from best to worst.

Respond in JSON format:
{{
  "ranked_indices": [list of numbers, best first],
  "scores": [list of scores 0-10 for each selected market],
  "reasoning": "brief explanation of ranking logic"
}}"""

        try:
            response = self.client.call(prompt, model='standard', temperature=0.5, response_format='json')
            result = json.loads(response)
            
            ranked_indices = result.get('ranked_indices', [])
            scores = result.get('scores', [])
            
            # Build ranked markets list
            ranked_markets = []
            for i, idx in enumerate(ranked_indices):
                if 0 <= idx < len(markets):
                    market = markets[idx].copy()
                    market['llm_score'] = scores[i] if i < len(scores) else 5.0
                    market['llm_rank'] = i + 1
                    ranked_markets.append(market)
            
            print(f"✓ Ranked {len(ranked_markets)} markets: {result.get('reasoning', '')}")
            return ranked_markets[:top_n]
            
        except Exception as e:
            print(f"Error in ranking: {e}")
            # Fallback: simple ranking by reward/volatility ratio
            for m in markets:
                vol = m.get('24_hour', 999)
                reward = m.get('gm_reward_per_100', 0)
                m['llm_score'] = reward / max(vol, 1.0)
            
            sorted_markets = sorted(markets, key=lambda x: x['llm_score'], reverse=True)
            return sorted_markets[:top_n]
    
    def get_trading_parameters(self, market: Dict[str, Any]) -> Dict[str, Any]:
        """
        Get recommended trading parameters for a specific market
        
        Args:
            market: Market data dictionary
            
        Returns:
            Dictionary with recommended parameters
        """
        prompt = f"""You are optimizing trading parameters for a market making bot.

Market:
- Question: {market.get('question', 'N/A')}
- Reward: ${market.get('gm_reward_per_100', 0):.2f} per $100
- Volatility (3h/24h): {market.get('3_hour', 'N/A')}/{market.get('24_hour', 'N/A')}
- Current Spread: {market.get('spread', 0):.3f}
- Price: {market.get('best_bid', 0):.3f} - {market.get('best_ask', 0):.3f}

Recommend optimal parameters:
1. trade_size: Initial order size in contracts (10-50 range)
2. max_size: Maximum position size (50-200 range)
3. param_type: 'conservative', 'moderate', or 'aggressive'

Consider:
- Higher volatility → smaller positions, conservative params
- Higher rewards → can justify larger positions
- Wider spreads → more aggressive positioning

Respond in JSON:
{{
  "trade_size": number,
  "max_size": number,
  "param_type": "conservative|moderate|aggressive",
  "reasoning": "brief explanation"
}}"""

        try:
            response = self.client.call(prompt, model='fast', temperature=0.4, response_format='json')
            result = json.loads(response)
            print(f"✓ Parameters for {market.get('question', '')[:50]}: {result.get('reasoning', '')}")
            return result
        except Exception as e:
            print(f"Error getting parameters: {e}")
            # Fallback to safe defaults
            return {
                'trade_size': 20,
                'max_size': 100,
                'param_type': 'moderate',
                'reasoning': 'Default fallback parameters'
            }


# Convenience functions
def analyze_market(market: Dict[str, Any], portfolio: Dict = None) -> Dict[str, Any]:
    """Analyze a single market"""
    advisor = MarketAdvisor()
    return advisor.analyze_single_market(market, portfolio)

def filter_markets(markets: List[Dict[str, Any]], max_markets: int = 20) -> List[str]:
    """Quick filter of markets"""
    advisor = MarketAdvisor()
    return advisor.batch_filter_markets(markets, max_markets)

def rank_markets(markets: List[Dict[str, Any]], top_n: int = 10, portfolio: Dict = None) -> List[Dict[str, Any]]:
    """Rank and return top markets"""
    advisor = MarketAdvisor()
    return advisor.rank_markets(markets, top_n, portfolio)

def get_parameters(market: Dict[str, Any]) -> Dict[str, Any]:
    """Get trading parameters for market"""
    advisor = MarketAdvisor()
    return advisor.get_trading_parameters(market)

