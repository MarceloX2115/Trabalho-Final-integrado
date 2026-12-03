import numpy as np
import pandas as pd
from sklearn.base import BaseEstimator, TransformerMixin

class LimpadorDadosBrutos(BaseEstimator, TransformerMixin):
    '''Transforma os dados no formato original (CSV/API) antes do ColumnTransformer, sem IDADE, SEXO ou MUNICIPIOS.'''
    def fit(self, X, y=None):
        return self

    def transform(self, X):
        df_t = X.copy()

        # 1. Extrair MES_ABERTURA e descartar DT_ABERTURA_DEMANDA
        dt = pd.to_datetime(df_t['DT_ABERTURA_DEMANDA'], errors='coerce')
        df_t['MES_ABERTURA'] = dt.dt.month
        df_t = df_t.drop(columns=['DT_ABERTURA_DEMANDA'])

        # 2. Padronizar '-' como ausente
        df_t['EPOCA_ADESAO_PLANO'] = df_t['EPOCA_ADESAO_PLANO'].replace('-', np.nan)

        # 3. Converter códigos numéricos para texto sem quebrar em nulos
        for col in ['REGISTRO_OPERADORA']:
            if col in df_t.columns:
                serie_num = pd.to_numeric(df_t[col], errors='coerce')
                df_t[col] = serie_num.map(lambda v: str(int(v)) if pd.notna(v) else np.nan).astype(object)

        # 4. Garantir que nulos (None / pd.NA vindos da API) virem np.nan para o scikit-learn
        for col in df_t.select_dtypes(include=['object', 'string', 'category']).columns:
            df_t[col] = df_t[col].astype(object).where(df_t[col].notna(), np.nan)

        return df_t
