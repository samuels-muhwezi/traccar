#!/bin/sh

PRESERVECONFIG=0
if [ -f /opt/traccar/conf/traccar.xml ]
then
    cp /opt/traccar/conf/traccar.xml /opt/traccar/conf/traccar.xml.saved
    PRESERVECONFIG=1
fi

mkdir -p /opt/traccar
cp -r * /opt/traccar
chmod -R go+rX /opt/traccar

getent group trackon >/dev/null || groupadd --system trackon
id -u trackon >/dev/null 2>&1 || useradd --system --gid trackon --home-dir /opt/traccar \
    --no-create-home --shell /usr/sbin/nologin trackon

install -d -o root -g trackon -m 0750 /etc/trackon
if [ ! -f /etc/trackon/trackon.env ]
then
    if [ ! -f /opt/traccar/trackon.env.example ]
    then
        echo "Missing /opt/traccar/trackon.env.example" >&2
        exit 1
    fi
    install -o root -g trackon -m 0640 /opt/traccar/trackon.env.example /etc/trackon/trackon.env
fi

install -d -o trackon -g trackon -m 0750 /opt/traccar/logs /opt/traccar/media

if [ ${PRESERVECONFIG} -eq 1 ] && [ -f /opt/traccar/conf/traccar.xml.saved ]
then
    mv -f /opt/traccar/conf/traccar.xml.saved /opt/traccar/conf/traccar.xml
fi

chown root:trackon /etc/trackon/trackon.env
chmod 0640 /etc/trackon/trackon.env

mv /opt/traccar/trackon.service /etc/systemd/system
chmod 664 /etc/systemd/system/trackon.service

systemctl daemon-reload
systemctl enable trackon.service

rm /opt/traccar/setup.sh
