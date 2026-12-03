import numpy as np
import pandas as pd
from sklearn.base import BaseEstimator, TransformerMixin

class LimpadorDadosBrutos(BaseEstimator, TransformerMixin):
    '''Transforma os dados no formato original (CSV/API) antes do ColumnTransformer.'''
    def fit(self, X, y=None):
        return self

    def transform(self, X):
        df_t = X.copy()

        # 1. Extrair MES_ABERTURA e descartar DT_ABERTURA_DEMANDA
        dt = pd.to_datetime(df_t['DT_ABERTURA_DEMANDA'], errors='coerce')
        df_t['MES_ABERTURA'] = dt.dt.month
        df_t = df_t.drop(columns=['DT_ABERTURA_DEMANDA'])

        # 2. Padronizar '-' e sexo inválido 'S' como ausente
        df_t['EPOCA_ADESAO_PLANO'] = df_t['EPOCA_ADESAO_PLANO'].replace('-', np.nan)
        df_t['SEXO_BENEFICIARIO'] = df_t['SEXO_BENEFICIARIO'].replace('S', np.nan)

        # 3. Idades impossíveis (< 0 ou > 110) como NaN
        idade = pd.to_numeric(df_t['IDADE_BENEFICIARIO'], errors='coerce')
        df_t['IDADE_BENEFICIARIO'] = idade.where((idade >= 0) & (idade <= 110), np.nan)

        # 4. Converter códigos numéricos para texto sem quebrar em nulos
        for col in ['REGISTRO_OPERADORA', 'CD_MUNICIPIO_LOCAL_ATENDIMENTO']:
            serie_num = pd.to_numeric(df_t[col], errors='coerce')
            df_t[col] = serie_num.map(lambda v: str(int(v)) if pd.notna(v) else np.nan).astype(object)

        # 5. Garantir que nulos (None / pd.NA vindos da API) virem np.nan para o scikit-learn
        for col in df_t.select_dtypes(include=['object', 'string', 'category']).columns:
            df_t[col] = df_t[col].astype(object).where(df_t[col].notna(), np.nan)

        return df_t
