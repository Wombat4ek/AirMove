#obraz z pythonem - na nim stawiamy backend
FROM python:3.13-slim
WORKDIR /app

#najpierw biblioteki, potem kod - docker nie instaluje bibliotek od nowa przy kazdej zmianie kodu
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app

#0.0.0.0 - zeby serwer byl widoczny spoza kontenera
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]