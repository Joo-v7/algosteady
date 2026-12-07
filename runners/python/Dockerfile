FROM python:3.14.10-slim-trixie

RUN install -d -m 0700 -o 10001 -g 10001 /work

ENV HOME=/work
WORKDIR /work
USER 10001:10001

CMD ["python3", "--version"]
